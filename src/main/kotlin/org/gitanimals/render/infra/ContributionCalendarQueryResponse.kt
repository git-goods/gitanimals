package org.gitanimals.render.infra

import org.gitanimals.render.domain.recap.DailyContribution
import java.time.LocalDate

internal class ContributionCalendarQueryResponse(val data: Data) {

    fun toDailyContributions(): List<DailyContribution> {
        val user = requireNotNull(data.user) { "Cannot find github user." }

        return user.contributionsCollection
            .contributionCalendar
            .weeks
            .flatMap { it.contributionDays }
            .map { DailyContribution(date = it.date, count = it.contributionCount) }
            .sortedBy { it.date }
    }

    class Data(
        val rateLimit: GithubContributionApi.RateLimit,
        val user: User?,
    ) {
        class User(val contributionsCollection: ContributionsCollection) {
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
        }
    }
}
