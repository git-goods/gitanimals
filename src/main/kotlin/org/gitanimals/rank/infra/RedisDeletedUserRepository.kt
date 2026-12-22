package org.gitanimals.rank.infra

import org.gitanimals.rank.domain.DeletedUserRepository
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

@Component
class RedisDeletedUserRepository(
    @Qualifier("gitanimalsRedisTemplate") private val redisTemplate: StringRedisTemplate,
) : DeletedUserRepository {

    override fun mark(userId: Long) {
        redisTemplate.opsForValue().set(key(userId), "true", TTL)
    }

    override fun isMarked(userId: Long): Boolean = redisTemplate.hasKey(key(userId))

    private fun key(userId: Long) = "DELETED_USER:$userId"

    private companion object {
        // identity 유저가 삭제되면 랭킹이 갱신되지 않으므로, 그때까지 처리 중인 메시지만 막으면 된다.
        private val TTL = 10.minutes.toJavaDuration()
    }
}
