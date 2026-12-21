package org.gitanimals.render.app

import org.gitanimals.render.app.response.RecapResponse
import org.gitanimals.render.domain.UserService
import org.gitanimals.render.domain.recap.ContributionRecap
import org.gitanimals.render.domain.recap.PetRecap
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service
import java.time.Clock
import java.time.LocalDate

@Service
class RecapFacade(
    private val userService: UserService,
    private val contributionApi: ContributionApi,
    private val clock: Clock = Clock.systemUTC(),
) {

    /**
     * GitHub 을 호출하는 동안 DB 커넥션을 잡지 않도록 트랜잭션을 걸지 않는다.
     * DB 에 있는 유저만 GitHub 에 조회한다. username 이 GraphQL 쿼리 문자열에 그대로 들어가기 때문이다.
     * 캐시 키는 소문자로 맞춘다. DB 조회가 대소문자를 가리지 않으면 표기만 바꾼 요청이 캐시를 비켜가 GitHub 을 다시 호출한다.
     */
    @Cacheable(value = ["recap_cache"], key = "#username.trim().toLowerCase() + ':' + #year")
    fun getRecap(username: String, year: Int): RecapResponse {
        val today = LocalDate.now(clock)
        require(year in FIRST_GITHUB_YEAR..today.year) {
            "Cannot get recap cause year must be between $FIRST_GITHUB_YEAR and ${today.year}. year: \"$year\""
        }

        val user = userService.getUserByName(username)
        val name = user.getName()

        val dailyContributions = contributionApi.getDailyContributions(name, year)
        val lastYear = year - 1
        val lastYearTotal = contributionApi.getContributionCount(name, listOf(lastYear))[lastYear] ?: 0

        return RecapResponse.of(
            username = name,
            year = year,
            contribution = ContributionRecap.of(
                year = year,
                days = dailyContributions,
                lastYearTotal = lastYearTotal,
                today = today,
            ),
            pets = PetRecap.of(personas = user.personas, year = year),
        )
    }

    private companion object {
        private const val FIRST_GITHUB_YEAR = 2008
    }
}
