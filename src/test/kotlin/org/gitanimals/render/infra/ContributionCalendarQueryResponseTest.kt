package org.gitanimals.render.infra

import io.kotest.assertions.throwables.shouldThrowExactly
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import org.gitanimals.render.domain.recap.DailyContribution
import org.gitanimals.render.domain.recap.YearlyContributions
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder
import java.time.LocalDate

@DisplayName("ContributionCalendarQueryResponse 클래스의")
internal class ContributionCalendarQueryResponseTest : DescribeSpec({

    val objectMapper = Jackson2ObjectMapperBuilder.json().build<com.fasterxml.jackson.databind.ObjectMapper>()

    describe("toYearlyContributions 메소드는") {
        it("주 단위 응답을 일별 기여로 펴고 작년 합계를 함께 돌려준다") {
            val response = objectMapper.readValue(
                """
                {
                  "data": {
                    "rateLimit": $RATE_LIMIT,
                    "user": {
                      "contributionsCollection": {
                        "contributionCalendar": {
                          "weeks": [
                            {
                              "contributionDays": [
                                {"date": "2026-01-01", "contributionCount": 3},
                                {"date": "2026-01-02", "contributionCount": 0}
                              ]
                            },
                            {
                              "contributionDays": [
                                {"date": "2026-01-03", "contributionCount": 7}
                              ]
                            }
                          ]
                        }
                      },
                      "lastYear": {
                        "contributionCalendar": {"totalContributions": 10}
                      }
                    }
                  }
                }
                """.trimIndent(),
                ContributionCalendarQueryResponse::class.java,
            )

            response.toYearlyContributions() shouldBe YearlyContributions(
                days = listOf(
                    DailyContribution(LocalDate.parse("2026-01-01"), 3),
                    DailyContribution(LocalDate.parse("2026-01-02"), 0),
                    DailyContribution(LocalDate.parse("2026-01-03"), 7),
                ),
                lastYearTotal = 10,
            )
        }

        it("user 가 null 이면 IllegalArgumentException 을 던진다") {
            val response = objectMapper.readValue(
                """{"data": {"rateLimit": $RATE_LIMIT, "user": null}}""",
                ContributionCalendarQueryResponse::class.java,
            )

            shouldThrowExactly<IllegalArgumentException> { response.toYearlyContributions() }
        }
    }
}) {
    private companion object {
        private const val RATE_LIMIT =
            """{"limit": 5000, "cost": 1, "remaining": 4999, "resetAt": "2026-01-01T00:00:00Z", "used": 1}"""
    }
}
