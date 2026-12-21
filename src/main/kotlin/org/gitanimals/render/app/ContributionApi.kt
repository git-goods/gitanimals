package org.gitanimals.render.app

import org.gitanimals.render.domain.recap.YearlyContributions

interface ContributionApi {

    fun getContributionCount(username: String, years: List<Int>): Map<Int, Int>

    fun getAllContributionYears(username: String): List<Int>

    /**
     * year 의 일별 기여와 그 전 해의 기여 합계를 한 번의 요청으로 가져온다.
     *
     * @throws GithubRateLimitExceededException 남은 GitHub 한도가 낮아 조회를 미뤄야 할 때
     */
    fun getYearlyContributions(username: String, year: Int): YearlyContributions
}
