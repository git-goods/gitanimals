package org.gitanimals.render.infra

import org.gitanimals.core.ratelimit.RateLimitable
import org.gitanimals.render.app.ContributionApi
import org.gitanimals.render.app.GithubRateLimitExceededException
import org.gitanimals.render.domain.recap.YearlyContributions
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.ClassPathResource
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import java.nio.charset.Charset
import java.time.LocalDateTime
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors

@Component
class GithubContributionApi(
    @Value("\${github.token}") private val token: String,
    @Qualifier("inmemoryGithubRateLimiter") private val rateLimiter: RateLimitable,
) : ContributionApi {

    private val restClient = RestClient.create("https://api.github.com/graphql")
    private val executors = Executors.newFixedThreadPool(50)

    private val logger = LoggerFactory.getLogger(this::class.simpleName)

    override fun getContributionCount(username: String, years: List<Int>): Map<Int, Int> {
        val contributionCountResponses = runCatching {
            callGetContributionCountApis(years, username)
        }.getOrElse {
            logger.warn(
                "[GithubContributionApi] Fail to retrieve user info from github. cause: ${it.message}",
                it
            )
            throw it
        }

        val ans = mutableMapOf<Int, Int>()
        years.withIndex().forEach {
            val index = it.index
            val year = it.value
            val completableFuture = contributionCountResponses[index]
            ans[year] = completableFuture.get()
        }

        return ans
    }

    private fun callGetContributionCountApis(
        years: List<Int>,
        username: String
    ): MutableList<CompletableFuture<Int>> = rateLimiter.acquire {
        val completableFutures = mutableListOf<CompletableFuture<Int>>()
        years.forEach { year ->
            val completableFuture = CompletableFuture.supplyAsync({
                restClient.post()
                    .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
                    .body(
                        mapOf(
                            "query" to contributionCountByYearQuery
                                .replaceFirst(NAME_FIX, username)
                                .replace(YEAR_FIX, year.toString())
                        )
                    )
                    .exchange { _, response ->
                        assertIsSuccess(response)

                        val data =
                            response.bodyTo(ContributionCountByYearQueryResponse::class.java)!!
                                .data

                        rateLimiter.update(
                            RateLimitable.RateLimit(
                                limit = data.rateLimit.limit,
                                remaining = data.rateLimit.remaining,
                                resetAt = data.rateLimit.resetAt,
                                used = data.rateLimit.used,
                            )
                        )

                        return@exchange data.user
                            .contributionsCollection
                            .contributionCalendar
                            .totalContributions
                    }
            }, executors)

            completableFutures.add(completableFuture)
        }
        return@acquire completableFutures
    }

    override fun getAllContributionYears(username: String): List<Int> = rateLimiter.acquire {
        return@acquire restClient.post()
            .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
            .body(mapOf("query" to contributionYearQuery.replace(NAME_FIX, username)))
            .exchange { _, response ->
                assertIsSuccess(response)

                val data = response.bodyTo(ContributionYearQueryResponse::class.java)!!
                    .data

                rateLimiter.update(
                    RateLimitable.RateLimit(
                        limit = data.rateLimit.limit,
                        remaining = data.rateLimit.remaining,
                        resetAt = data.rateLimit.resetAt,
                        used = data.rateLimit.used,
                    )
                )

                return@exchange data.user
                    .contributionsCollection
                    .contributionYears
            }
    }

    override fun getYearlyContributions(username: String, year: Int): YearlyContributions {
        // acquire(limitPercent) 는 거절할 때마다 Slack 을 보내므로, 공개 조회인 리캡은 한도를 직접 확인한다.
        rateLimiter.findRateLimit()?.let {
            if (it.getRemainPercentage() < YEARLY_CONTRIBUTIONS_LIMIT_PERCENT) {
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
                    assertIsSuccess(response)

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

    private fun assertIsSuccess(response: RestClient.RequestHeadersSpec.ConvertibleClientHttpResponse) {
        require(response.statusCode.is2xxSuccessful) {
            "Bad request cause status : \"${response.statusText}\" message : \"${
                response.bodyTo(
                    String::class.java
                )
            }\""
        }
    }

    private class ContributionYearQueryResponse(val data: Data) {
        class Data(
            val rateLimit: RateLimit,
            val user: User,
        ) {
            class User(val contributionsCollection: ContributionsCollection) {
                class ContributionsCollection(
                    val contributionYears: List<Int>,
                )
            }
        }
    }

    private class ContributionCountByYearQueryResponse(val data: Data) {
        class Data(
            val rateLimit: RateLimit,
            val user: User,
        ) {

            class User(val contributionsCollection: ContributionsCollection) {
                class ContributionsCollection(
                    val contributionCalendar: ContributionCalendar,
                ) {
                    class ContributionCalendar(
                        val totalContributions: Int,
                    )
                }
            }

        }
    }

    class RateLimit(
        val limit: Int,
        val cost: Int,
        val remaining: Int,
        val resetAt: LocalDateTime,
        val used: Int,
    )

    companion object {
        private const val NAME_FIX = "*{name}"
        private const val YEAR_FIX = "*{year}"
        private const val LAST_YEAR_FIX = "*{last-year}"

        // 기여 갱신·신규 가입 같은 핵심 흐름이 같은 토큰을 쓰므로, 리캡은 한도가 넉넉할 때만 조회한다.
        private const val YEARLY_CONTRIBUTIONS_LIMIT_PERCENT = 30.0

        private val contributionYearQuery: String =
            ClassPathResource("github-graphql/contribution-year.graphql")
                .getContentAsString(Charset.defaultCharset())

        private val contributionCalendarByYearQuery =
            ClassPathResource("github-graphql/contribution-calendar-by-year.graphql")
                .getContentAsString(Charset.defaultCharset())

        private val contributionCountByYearQuery =
            ClassPathResource("github-graphql/contribution-count-by-year.graphql")
                .getContentAsString(Charset.defaultCharset())
    }
}
