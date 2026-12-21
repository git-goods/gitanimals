package org.gitanimals.render.infra

import io.kotest.assertions.throwables.shouldThrowExactly
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.gitanimals.core.ratelimit.RateLimitable
import org.gitanimals.render.app.GithubRateLimitExceededException
import java.time.LocalDateTime

@DisplayName("GithubContributionApi 클래스의")
internal class GithubContributionApiTest : DescribeSpec({

    describe("getYearlyContributions 메소드는") {
        it("남은 GitHub 한도가 30% 아래면 GitHub 을 호출하지 않고 거절한다") {
            val rateLimiter = mockk<RateLimitable>()
            every { rateLimiter.findRateLimit() } returns RateLimitable.RateLimit(
                limit = 5000,
                remaining = 1499,
                resetAt = LocalDateTime.parse("2026-12-21T01:00:00"),
                used = 3501,
            )
            val githubContributionApi = GithubContributionApi(token = "token", rateLimiter = rateLimiter)

            shouldThrowExactly<GithubRateLimitExceededException> {
                githubContributionApi.getYearlyContributions("devxb", 2026)
            }

            verify(exactly = 0) { rateLimiter.acquire<Any>(any(), any()) }
        }
    }
})
