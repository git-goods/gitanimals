package org.gitanimals.render.app

import io.kotest.assertions.throwables.shouldThrowExactly
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.gitanimals.core.JacksonConfig
import org.gitanimals.core.clock
import org.gitanimals.render.domain.UserService
import org.gitanimals.render.domain.persona
import org.gitanimals.render.domain.recap.DailyContribution
import org.gitanimals.render.domain.recap.YearlyContributions
import org.gitanimals.render.domain.user
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@DisplayName("RecapFacade 클래스의")
internal class RecapFacadeTest : DescribeSpec({

    val userService = mockk<UserService>()
    val contributionApi = mockk<ContributionApi>()
    val facade = RecapFacade(userService = userService, contributionApi = contributionApi)
    val originalClock = clock

    beforeSpec { clock = Clock.fixed(Instant.parse("2026-12-21T00:00:00Z"), ZoneOffset.UTC) }
    afterSpec { clock = originalClock }

    val userWithOnePersonaCreatedIn2026 = user(name = "devxb").also {
        it.personas.add(persona(user = it, level = 7, createdAt = Instant.parse("2026-08-03T04:12:00Z")))
    }

    fun stubSuccess() {
        every { userService.getUserByName("devxb") } returns userWithOnePersonaCreatedIn2026
        every { contributionApi.getYearlyContributions("devxb", 2026) } returns YearlyContributions(
            days = listOf(DailyContribution(LocalDate.parse("2026-01-01"), 3)),
            lastYearTotal = 10,
        )
    }

    beforeEach { clearMocks(userService, contributionApi) }

    describe("getRecap 메소드는") {
        it("기여와 펫을 합쳐 응답을 만든다") {
            stubSuccess()

            val response = facade.getRecap("devxb", 2026)

            response.username shouldBe "devxb"
            response.year shouldBe 2026
            response.contribution.total shouldBe 3
            response.contribution.lastYearTotal shouldBe 10
            response.pets.newPets.size shouldBe 1
            response.pets.top.size shouldBe 1
        }

        it("요청에 쓴 표기가 아니라 DB 에 저장된 이름으로 GitHub 을 조회한다") {
            stubSuccess()
            every { userService.getUserByName("DEVXB") } returns userWithOnePersonaCreatedIn2026

            val response = facade.getRecap("DEVXB", 2026)

            response.username shouldBe "devxb"
            verify(exactly = 1) { contributionApi.getYearlyContributions("devxb", 2026) }
            verify(exactly = 0) { contributionApi.getYearlyContributions("DEVXB", any()) }
        }

        it("GitHub 이 생기기 전 연도는 거절한다") {
            shouldThrowExactly<IllegalArgumentException> { facade.getRecap("devxb", 2007) }
        }

        it("미래 연도는 거절하고 GitHub 을 호출하지 않는다") {
            shouldThrowExactly<IllegalArgumentException> { facade.getRecap("devxb", 2027) }

            verify(exactly = 0) { contributionApi.getYearlyContributions(any(), any()) }
        }

        it("없는 유저면 GitHub 을 호출하지 않는다") {
            every { userService.getUserByName("nobody") } throws
                IllegalArgumentException("Cannot find exists user by name \"nobody\"")

            shouldThrowExactly<IllegalArgumentException> { facade.getRecap("nobody", 2026) }

            verify(exactly = 0) { contributionApi.getYearlyContributions(any(), any()) }
        }

        it("GitHub 호출이 실패하면 예외를 그대로 던진다") {
            every { userService.getUserByName("devxb") } returns userWithOnePersonaCreatedIn2026
            every { contributionApi.getYearlyContributions("devxb", 2026) } throws
                IllegalArgumentException("Bad request")

            shouldThrowExactly<IllegalArgumentException> { facade.getRecap("devxb", 2026) }
        }

        it("날짜는 문자열로 직렬화된다") {
            stubSuccess()
            val objectMapper = JacksonConfig().objectMapper()

            val json = objectMapper.readTree(
                objectMapper.writeValueAsString(facade.getRecap("devxb", 2026))
            )

            json["contribution"]["busiestDay"]["date"].asText() shouldBe "2026-01-01"
            json["contribution"]["longestStreak"]["from"].asText() shouldBe "2026-01-01"
            json["contribution"]["days"][0]["date"].asText() shouldBe "2026-01-01"
            json["contribution"]["topDayOfWeek"]["dayOfWeek"].asText() shouldBe "THURSDAY"
            json["pets"]["newPets"][0]["joinedAt"].asText() shouldBe "2026-08-03T04:12:00Z"
            json["contribution"]["months"].size() shouldBe 12
        }
    }
})
