package org.gitanimals.render.infra

import org.gitanimals.render.domain.recap.DailyContribution
import org.gitanimals.render.domain.recap.YearlyContributions
import java.time.LocalDate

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
        val rateLimit: GithubContributionApi.RateLimit,
        val user: User?,
    ) {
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
