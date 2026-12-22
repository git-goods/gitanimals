package org.gitanimals.supports.recap

import java.time.LocalDate
import java.time.LocalDateTime

internal class ContributionCalendarQueryResponse(val data: Data) {

    fun toYearlyContributions(): YearlyContributions {
        val user = requireNotNull(data.user) { "Cannot find github user." }

        return YearlyContributions(
            days = user.contributionsCollection
                .contributionCalendar
                .weeks
                .flatMap { it.contributionDays }
                .map { DailyContribution(date = it.date, count = it.contributionCount) },
            lastYearTotal = user.lastYear.contributionCalendar.totalContributions,
        )
    }

    class Data(
        val rateLimit: RateLimit,
        val user: User?,
    ) {
        class RateLimit(
            val limit: Int,
            val remaining: Int,
            val resetAt: LocalDateTime,
            val used: Int,
        )

        class User(
            val contributionsCollection: ContributionsCollection,
            val lastYear: LastYear,
        ) {
            class ContributionsCollection(val contributionCalendar: ContributionCalendar) {
                class ContributionCalendar(val weeks: List<Week>) {
                    class Week(val contributionDays: List<ContributionDay>) {
                        class ContributionDay(
                            val date: LocalDate,
                            val contributionCount: Int,
                        )
                    }
                }
            }

            class LastYear(val contributionCalendar: ContributionCalendar) {
                class ContributionCalendar(val totalContributions: Int)
            }
        }
    }
}
