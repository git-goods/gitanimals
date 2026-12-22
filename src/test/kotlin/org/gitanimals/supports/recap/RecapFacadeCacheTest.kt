package org.gitanimals.supports.recap

import io.kotest.assertions.throwables.shouldThrowExactly
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.gitanimals.render.domain.UserService
import org.gitanimals.render.domain.user
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.EnableCaching
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.test.context.ContextConfiguration
import java.time.LocalDate
import java.time.ZoneOffset

@ContextConfiguration(
    classes = [
        RecapCacheConfigurer::class,
        RecapFacade::class,
        RecapFacadeCacheTest.MockConfiguration::class,
    ]
)
@DisplayName("RecapFacade 의 캐시는")
internal class RecapFacadeCacheTest(
    private val recapFacade: RecapFacade,
    private val userService: UserService,
    private val githubRecapApi: GithubRecapApi,
    private val cacheManager: CacheManager,
) : DescribeSpec({

    val year = LocalDate.now(ZoneOffset.UTC).year
    val yearlyContributions = YearlyContributions(
        days = listOf(DailyContribution(LocalDate.of(year, 1, 1), 3)),
        lastYearTotal = 10,
    )

    beforeEach {
        clearMocks(userService, githubRecapApi)
        cacheManager.getCache("recap_cache")!!.clear()
        every { userService.getUserByName(any()) } returns user(name = "devxb")
    }

    describe("getRecap 을 같은 유저와 연도로 다시 부르면") {
        it("GitHub 을 다시 호출하지 않는다") {
            every { githubRecapApi.getYearlyContributions("devxb", year) } returns yearlyContributions

            val first = recapFacade.getRecap("devxb", year)
            val second = recapFacade.getRecap("DevXB", year)

            second shouldBe first
            verify(exactly = 1) { githubRecapApi.getYearlyContributions("devxb", year) }
        }
    }

    describe("GitHub 호출이 실패하면") {
        it("실패를 캐시에 남기지 않아 다음 요청이 다시 조회한다") {
            every { githubRecapApi.getYearlyContributions("devxb", year) } throws
                IllegalArgumentException("Bad request") andThen yearlyContributions

            shouldThrowExactly<IllegalArgumentException> { recapFacade.getRecap("devxb", year) }
            val recovered = recapFacade.getRecap("devxb", year)

            recovered.contribution.total shouldBe 3
            verify(exactly = 2) { githubRecapApi.getYearlyContributions("devxb", year) }
        }
    }
}) {

    @Configuration
    @EnableCaching
    class MockConfiguration {
        @Bean
        fun userService(): UserService = mockk()

        @Bean
        fun githubRecapApi(): GithubRecapApi = mockk()
    }
}
