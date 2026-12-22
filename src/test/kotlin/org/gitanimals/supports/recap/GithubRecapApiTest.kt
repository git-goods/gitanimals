package org.gitanimals.supports.recap

import io.kotest.assertions.throwables.shouldThrowExactly
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.gitanimals.core.ratelimit.RateLimitable
import java.time.LocalDateTime

@DisplayName("GithubRecapApi 클래스의")
internal class GithubRecapApiTest : DescribeSpec({

    describe("getYearlyContributions 메소드는") {
        it("남은 GitHub 한도가 30% 아래면 GitHub 을 호출하지 않고 거절한다") {
            val rateLimiter = mockk<RateLimitable>()
            every { rateLimiter.findRateLimit() } returns RateLimitable.RateLimit(
                limit = 5000,
                remaining = 1499,
                resetAt = LocalDateTime.parse("2026-12-21T01:00:00"),
                used = 3501,
            )
            val githubRecapApi = GithubRecapApi(token = "token", rateLimiter = rateLimiter)

            shouldThrowExactly<GithubRateLimitExceededException> {
                githubRecapApi.getYearlyContributions("devxb", 2026)
            }

            verify(exactly = 0) { rateLimiter.acquire<Any>(any(), any()) }
        }
    }
})
