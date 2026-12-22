package org.gitanimals.supports.recap

import org.gitanimals.core.ratelimit.RateLimitable
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.ClassPathResource
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import java.nio.charset.Charset

@Component
class GithubRecapApi(
    @Value("\${github.token}") private val token: String,
    @Qualifier("inmemoryGithubRateLimiter") private val rateLimiter: RateLimitable,
) {

    private val restClient = RestClient.create("https://api.github.com/graphql")

    /**
     * year 의 일별 기여와 그 전 해의 기여 합계를 한 번의 요청으로 가져온다.
     *
     * @throws GithubRateLimitExceededException 남은 GitHub 한도가 낮아 조회를 미뤄야 할 때
     */
    fun getYearlyContributions(username: String, year: Int): YearlyContributions {
        // acquire(limitPercent) 는 거절할 때마다 Slack 을 보내므로, 공개 조회인 리캡은 한도를 직접 확인한다.
        rateLimiter.findRateLimit()?.let {
            if (it.getRemainPercentage() < LIMIT_PERCENT) {
                throw GithubRateLimitExceededException(
                    "Cannot get yearly contributions cause github rate limit is low. Try again later."
                )
            }
        }

        return rateLimiter.acquire {
            return@acquire restClient.post()
                .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
                .body(
                    mapOf(
                        "query" to contributionCalendarByYearQuery
                            .replaceFirst(NAME_FIX, username)
                            .replace(YEAR_FIX, year.toString())
                            .replace(LAST_YEAR_FIX, (year - 1).toString())
                    )
                )
                .exchange { _, response ->
                    require(response.statusCode.is2xxSuccessful) {
                        "Bad request cause status : \"${response.statusText}\" message : \"${
                            response.bodyTo(String::class.java)
                        }\""
                    }

                    val calendarResponse =
                        response.bodyTo(ContributionCalendarQueryResponse::class.java)!!
                    val rateLimit = calendarResponse.data.rateLimit

                    rateLimiter.update(
                        RateLimitable.RateLimit(
                            limit = rateLimit.limit,
                            remaining = rateLimit.remaining,
                            resetAt = rateLimit.resetAt,
                            used = rateLimit.used,
                        )
                    )

                    return@exchange calendarResponse.toYearlyContributions()
                }
        }
    }

    private companion object {
        private const val NAME_FIX = "*{name}"
        private const val YEAR_FIX = "*{year}"
        private const val LAST_YEAR_FIX = "*{last-year}"

        // 기여 갱신·신규 가입 같은 핵심 흐름이 같은 토큰을 쓰므로, 리캡은 한도가 넉넉할 때만 조회한다.
        private const val LIMIT_PERCENT = 30.0

        private val contributionCalendarByYearQuery =
            ClassPathResource("github-graphql/contribution-calendar-by-year.graphql")
                .getContentAsString(Charset.defaultCharset())
    }
}
