package org.gitanimals.supports.orchestrate

import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.gitanimals.core.IdGenerator
import org.gitanimals.core.PersonaType
import org.gitanimals.core.auth.UserEntryPoint
import org.gitanimals.guild.domain.*
import org.gitanimals.guild.domain.GuildService.Companion.loadMembers
import org.gitanimals.guild.domain.GuildService.Companion.loadWaitMembers
import org.gitanimals.rank.domain.*
import org.gitanimals.rank.domain.history.RankHistory
import org.gitanimals.rank.domain.history.RankHistoryRepository
import org.gitanimals.rank.domain.history.RankHistoryService
import org.gitanimals.rank.domain.history.Winner
import org.gitanimals.render.domain.*
import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.data.jpa.repository.config.EnableJpaRepositories
import org.springframework.data.repository.findByIdOrNull
import org.springframework.test.context.ContextConfiguration

@DataJpaTest
@ContextConfiguration(
    classes = [
        DeleteUserFacade::class,
        UserService::class,
        GuildService::class,
        UserContributionRankService::class,
        GuildContributionRankService::class,
        RankHistoryService::class,
    ]
)
@EntityScan(basePackages = ["org.gitanimals"])
@EnableJpaRepositories(basePackages = ["org.gitanimals"])
@DisplayName("DeleteUserFacade 클래스의")
internal class DeleteUserFacadeTest(
    private val deleteUserFacade: DeleteUserFacade,
    private val guildService: GuildService,
    private val userRepository: UserRepository,
    private val guildRepository: GuildRepository,
    private val userContributionRankRepository: UserContributionRankRepository,
    private val guildContributionRankRepository: GuildContributionRankRepository,
    private val rankHistoryRepository: RankHistoryRepository,
) : DescribeSpec({

    afterEach {
        userRepository.deleteAll()
        guildRepository.deleteAll()
        userContributionRankRepository.deleteAll()
        guildContributionRankRepository.deleteAll()
        rankHistoryRepository.deleteAll()
    }

    fun deleteUser(entryPoint: UserEntryPoint = UserEntryPoint.GITHUB) = deleteUserFacade.deleteUser(
        userId = USER_ID,
        username = USERNAME,
        entryPoint = entryPoint,
        authenticationId = AUTHENTICATION_ID,
    )

    fun saveUser(name: String, authenticationId: String?) = userRepository.save(
        user(name = name, authInfo = authenticationId?.let { UserAuthInfo(EntryPoint.GITHUB, it) })
            .apply { addPersona(IdGenerator.generate(), PersonaType.CAT, 1) }
    )

    describe("deleteUser 메소드는") {
        context("인증 정보가 일치하는 유저가 있으면,") {
            it("이름이 달라도 삭제하고, 이름만 같은 다른 유저는 삭제하지 않는다.") {
                val target = saveUser(name = "previous-name", authenticationId = AUTHENTICATION_ID)
                val other = saveUser(name = USERNAME, authenticationId = "other")

                deleteUser()

                userRepository.findByIdOrNull(target.id).shouldBeNull()
                userRepository.findByIdOrNull(other.id).shouldNotBeNull()
            }
        }

        context("인증 정보가 일치하는 유저가 없고,") {
            it("이름이 같은 유저에 인증 정보가 없으면 삭제한다.") {
                val target = saveUser(name = USERNAME, authenticationId = null)

                deleteUser()

                userRepository.findByIdOrNull(target.id).shouldBeNull()
            }

            it("이름이 같은 유저에 다른 인증 정보가 있으면 삭제하지 않는다.") {
                val other = saveUser(name = USERNAME, authenticationId = "other")

                deleteUser()

                userRepository.findByIdOrNull(other.id).shouldNotBeNull()
            }
        }

        context("GITHUB 유저가 아니면,") {
            it("render 유저를 삭제하지 않는다.") {
                val other = saveUser(name = USERNAME, authenticationId = AUTHENTICATION_ID)

                deleteUser(UserEntryPoint.APPLE)

                userRepository.findByIdOrNull(other.id).shouldNotBeNull()
            }
        }

        context("길드장이고 멤버가 있으면,") {
            it("기여도가 가장 높은 멤버를 길드장으로 바꾸고 나머지 멤버는 유지한다.") {
                val guild = guild(leader = leader(userId = USER_ID)).also {
                    it.joinMember(userId = 2L, contributions = 10L)
                    it.joinMember(userId = 3L, contributions = 30L)
                    it.joinMember(userId = 4L, contributions = 20L)
                }
                guildRepository.save(guild)

                deleteUser()

                val result = guildService.getGuildById(guild.id, loadMembers)
                result.getLeaderUserId() shouldBe 3L
                result.getLeaderContributions() shouldBe 30L
                result.getMembers().map { it.userId }.toSet() shouldBe setOf(2L, 4L)
            }
        }

        context("길드장이고 멤버가 없으면,") {
            it("대기자가 있어도 길드와 길드 랭킹을 삭제한다.") {
                val guild = guild(leader = leader(userId = USER_ID), autoJoin = false)
                guild.joinMember(userId = 2L, contributions = 10L)
                guildRepository.save(guild)
                guildContributionRankRepository.save(
                    GuildContributionRank.create("image", guild.id, guild.getTitle(), 10L)
                )

                deleteUser()

                guildRepository.findByIdOrNull(guild.id).shouldBeNull()
                guildContributionRankRepository.findByGuildId(guild.id).shouldBeNull()
            }
        }

        context("길드의 멤버나 대기자이면,") {
            it("길드에서 제외하고 다른 유저는 유지한다.") {
                val memberGuild = guild(id = 1L, title = "member", leader = leader(userId = 99L)).also {
                    it.joinMember(userId = USER_ID, contributions = 10L)
                    it.joinMember(userId = 2L, contributions = 10L)
                }
                val waitGuild =
                    guild(id = 2L, title = "wait", leader = leader(userId = 99L), autoJoin = false).also {
                        it.joinMember(userId = USER_ID, contributions = 10L)
                        it.joinMember(userId = 2L, contributions = 10L)
                    }
                guildRepository.saveAll(listOf(memberGuild, waitGuild))

                deleteUser()

                guildService.getGuildById(memberGuild.id, loadMembers)
                    .getMembers().map { it.userId } shouldBe listOf(2L)
                guildService.getGuildById(waitGuild.id, loadWaitMembers)
                    .getWaitMembers().map { it.userId } shouldBe listOf(2L)
            }
        }

        context("랭킹 정보가 있으면,") {
            it("랭킹은 삭제하고 유저 수상 기록만 익명으로 바꾼다.") {
                userContributionRankRepository.save(
                    UserContributionRank.create("image", USER_ID, USERNAME, 10L)
                )
                val userHistory = rankHistoryRepository.save(
                    rankHistory(1L, RankQueryRepository.RankType.WEEKLY_USER_CONTRIBUTIONS)
                )
                val guildHistory = rankHistoryRepository.save(
                    rankHistory(2L, RankQueryRepository.RankType.WEEKLY_GUILD_CONTRIBUTIONS)
                )

                deleteUser()

                userContributionRankRepository.findByUserId(USER_ID).shouldBeNull()
                rankHistoryRepository.findByIdOrNull(userHistory.id)!!.winner.name shouldBe "deleted-user"
                rankHistoryRepository.findByIdOrNull(userHistory.id)!!.winner.id shouldBe 0L
                rankHistoryRepository.findByIdOrNull(guildHistory.id)!!.winner.name shouldBe USERNAME
            }
        }

        context("이미 삭제된 유저여도,") {
            it("예외를 던지지 않는다.") {
                shouldNotThrowAny {
                    deleteUser()
                    deleteUser()
                }
            }
        }
    }
}) {
    private companion object {
        private const val USER_ID = 1L
        private const val USERNAME = "devxb"
        private const val AUTHENTICATION_ID = "12345"

        private fun Guild.joinMember(userId: Long, contributions: Long) = join(
            memberUserId = userId,
            memberName = "member-$userId",
            memberPersonaId = userId,
            memberContributions = contributions,
            memberPersonaType = PersonaType.GOOSE,
        )

        private fun rankHistory(id: Long, rankType: RankQueryRepository.RankType) = RankHistory(
            id = id,
            ranks = 0,
            prize = 1000,
            rankType = rankType,
            winner = Winner(USER_ID, USERNAME),
        )
    }
}
