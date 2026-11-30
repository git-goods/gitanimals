package org.gitanimals.supports.orchestrate

import org.gitanimals.core.auth.UserEntryPoint
import org.gitanimals.guild.domain.GuildService
import org.gitanimals.rank.domain.GuildContributionRankService
import org.gitanimals.rank.domain.UserContributionRankService
import org.gitanimals.rank.domain.history.RankHistoryService
import org.gitanimals.render.domain.EntryPoint
import org.gitanimals.render.domain.UserService
import org.springframework.orm.ObjectOptimisticLockingFailureException
import org.springframework.retry.annotation.Retryable
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class DeleteUserFacade(
    private val userService: UserService,
    private val guildService: GuildService,
    private val userContributionRankService: UserContributionRankService,
    private val guildContributionRankService: GuildContributionRankService,
    private val rankHistoryService: RankHistoryService,
) {

    // 삭제는 롤백할 수 없어 Saga 대신 한 트랜잭션으로 묶는다. 이미 삭제된 유저여도 성공하므로 다시 호출할 수 있다.
    @Transactional
    @Retryable(ObjectOptimisticLockingFailureException::class)
    fun deleteUser(
        userId: Long,
        username: String,
        entryPoint: UserEntryPoint,
        authenticationId: String,
    ) {
        val disbandedGuildIds = guildService.deleteUser(userId)

        disbandedGuildIds.forEach { guildContributionRankService.deleteByGuildIdIfExists(it) }
        userContributionRankService.deleteByUserIdIfExists(userId)
        rankHistoryService.anonymizeUser(userId)

        if (entryPoint == UserEntryPoint.GITHUB) {
            userService.deleteUserIfExists(username, EntryPoint.GITHUB, authenticationId)
        }
    }
}
