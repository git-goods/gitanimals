package org.gitanimals.rank.app

import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.gitanimals.core.GuildExistenceChecker
import org.gitanimals.rank.domain.*
import org.gitanimals.rank.domain.RankQueryRepository.RankType

@DisplayName("삭제된 유저와 길드의 랭킹 갱신은")
internal class UpdateContributionAfterDeletedTest : DescribeSpec({

    describe("updateUserWeeklyContributions 메소드는") {
        listOf(true, false).forEach { isDeleted ->
            it("유저의 탈퇴 여부가 ${isDeleted}일 때, 탈퇴했을 때만 랭킹을 다시 삭제한다.") {
                val rank = UserContributionRank.create("image", 1L, "devxb", 10L)
                val service = mockk<UserContributionRankService>(relaxed = true) {
                    every { updateContribution(any()) } returns rank
                }
                val rankQueryRepository = mockk<RankQueryRepository>(relaxed = true)
                val facade = UpdateUserContributionFacade(
                    identityApi = mockk {
                        every { getUserByName("devxb") } returns IdentityApi.UserResponse("1", "devxb", "0", "image")
                    },
                    rankContributionApi = mockk { every { getContributionsBySpecificDays(any(), any(), any()) } returns 10 },
                    userContributionRankService = service,
                    deletedUserRepository = mockk { every { isMarked(1L) } returns isDeleted },
                    rankQueryRepository = rankQueryRepository,
                )

                facade.updateUserWeeklyContributions("devxb")

                val times = if (isDeleted) 1 else 0
                verify(exactly = times) { service.deleteByUserIdIfExists(1L) }
                verify(exactly = times) {
                    rankQueryRepository.deleteRank(RankType.WEEKLY_USER_CONTRIBUTIONS, RankId(rank.id))
                }
            }
        }
    }

    describe("updateContribution 메소드는") {
        listOf(true, false).forEach { exists ->
            it("길드의 존재 여부가 ${exists}일 때, 없을 때만 랭킹을 다시 삭제한다.") {
                val rank = GuildContributionRank.create("image", 1L, "guild", 10L)
                val service = mockk<GuildContributionRankService>(relaxed = true) {
                    every { updateContribution(any()) } returns rank
                }
                val rankQueryRepository = mockk<RankQueryRepository>(relaxed = true)
                val facade = UpdateGuildContributionFacade(
                    guildExistenceChecker = GuildExistenceChecker { exists },
                    guildContributionRankService = service,
                    rankQueryRepository = rankQueryRepository,
                )

                facade.updateContribution(rank)

                val times = if (exists) 0 else 1
                verify(exactly = times) { service.deleteByGuildIdIfExists(1L) }
                verify(exactly = times) {
                    rankQueryRepository.deleteRank(RankType.WEEKLY_GUILD_CONTRIBUTIONS, RankId(rank.id))
                }
            }
        }
    }
})
