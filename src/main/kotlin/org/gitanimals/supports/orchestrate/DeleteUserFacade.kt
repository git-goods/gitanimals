package org.gitanimals.supports.orchestrate

import org.gitanimals.core.auth.UserEntryPoint
import org.gitanimals.guild.domain.GuildService
import org.gitanimals.guild.domain.RandomGuildCache
import org.gitanimals.rank.domain.DeletedUserRepository
import org.gitanimals.rank.domain.GuildContributionRankService
import org.gitanimals.rank.domain.UserContributionRankService
import org.gitanimals.rank.domain.history.RankHistoryService
import org.gitanimals.render.app.GithubRestApi
import org.gitanimals.render.domain.EntryPoint
import org.gitanimals.render.domain.UserService
import org.slf4j.LoggerFactory
import org.springframework.dao.ConcurrencyFailureException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.retry.annotation.Retryable
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionTemplate

@Component
class DeleteUserFacade(
    private val userService: UserService,
    private val guildService: GuildService,
    private val userContributionRankService: UserContributionRankService,
    private val guildContributionRankService: GuildContributionRankService,
    private val rankHistoryService: RankHistoryService,
    private val deletedUserRepository: DeletedUserRepository,
    private val randomGuildCache: RandomGuildCache,
    private val githubRestApi: GithubRestApi,
    private val transactionTemplate: TransactionTemplate,
) {

    private val logger = LoggerFactory.getLogger(this::class.simpleName)

    // 삭제는 롤백할 수 없어 Saga 대신 한 트랜잭션으로 묶는다. 이미 삭제된 유저여도 성공하므로 다시 호출할 수 있다.
    @Retryable(
        retryFor = [ConcurrencyFailureException::class, DataIntegrityViolationException::class],
        maxAttempts = 10,
    )
    fun deleteUser(
        userId: Long,
        username: String,
        entryPoint: UserEntryPoint,
        authenticationId: String,
    ) {
        require(entryPoint != UserEntryPoint.ANY) { "Cannot delete user by entryPoint \"$entryPoint\"" }

        val isGithubUser = entryPoint == UserEntryPoint.GITHUB
        val isNameOwner = isGithubUser && isOwnerOfUserWithoutAuthInfo(username, authenticationId)
        deletedUserRepository.mark(userId)

        transactionTemplate.executeWithoutResult {
            val disbandedGuildIds = guildService.deleteUser(userId)

            disbandedGuildIds.forEach { guildContributionRankService.deleteByGuildIdIfExists(it) }
            userContributionRankService.deleteByUserIdIfExists(userId)
            rankHistoryService.anonymizeUser(userId)

            if (isGithubUser) {
                userService.deleteByAuthInfoIfExists(EntryPoint.GITHUB, authenticationId)
            }
            if (isNameOwner) {
                userService.deleteWithoutAuthInfoIfExists(username)
            }
        }

        // 커밋 전에 비우면 삭제되기 전의 데이터가 다시 캐시될 수 있다.
        rankHistoryService.evictTop3History()
        randomGuildCache.updateForce()
    }

    // 이름만 같은 다른 유저가 삭제되지 않게, 지금 그 이름을 쓰는 GitHub 유저인지 확인한다.
    private fun isOwnerOfUserWithoutAuthInfo(username: String, authenticationId: String): Boolean {
        if (userService.existsWithoutAuthInfo(username).not()) {
            return false
        }

        return runCatching {
            githubRestApi.getGithubUser(username).id == authenticationId
        }.getOrElse {
            if (it is IllegalArgumentException && it.message.orEmpty().contains("Not Found")) {
                logger.warn("[DeleteUserFacade] Skip deleting user without authInfo cause github user does not exist. username: \"$username\"")
                return false
            }
            throw IllegalStateException("Cannot verify owner of username \"$username\"", it)
        }
    }
}
