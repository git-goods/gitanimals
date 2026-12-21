package org.gitanimals.render.app

import org.gitanimals.render.domain.recap.DailyContribution

interface ContributionApi {

    fun getContributionCount(username: String, years: List<Int>): Map<Int, Int>

    fun getAllContributionYears(username: String): List<Int>

    fun getDailyContributions(username: String, year: Int): List<DailyContribution>
}
