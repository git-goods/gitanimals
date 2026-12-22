package org.gitanimals.rank.app

import org.gitanimals.core.GuildExistenceChecker
import org.gitanimals.rank.domain.GuildContributionRank
import org.gitanimals.rank.domain.GuildContributionRankService
import org.gitanimals.rank.domain.RankId
import org.gitanimals.rank.domain.RankQueryRepository
import org.springframework.stereotype.Component

@Component
class UpdateGuildContributionFacade(
    private val guildExistenceChecker: GuildExistenceChecker,
    private val guildContributionRankService: GuildContributionRankService,
    private val rankQueryRepository: RankQueryRepository,
) {

    fun updateContribution(updatedGuildContributionRank: GuildContributionRank) {
        val guildRank = guildContributionRankService.updateContribution(updatedGuildContributionRank)

        // 저장하는 동안 길드가 해산될 수 있어, 저장한 뒤에 확인한다.
        if (guildExistenceChecker.exists(guildRank.guildId).not()) {
            guildContributionRankService.deleteByGuildIdIfExists(guildRank.guildId)
            rankQueryRepository.deleteRank(
                rankType = RankQueryRepository.RankType.WEEKLY_GUILD_CONTRIBUTIONS,
                rankId = RankId(guildRank.id),
            )
        }
    }
}
