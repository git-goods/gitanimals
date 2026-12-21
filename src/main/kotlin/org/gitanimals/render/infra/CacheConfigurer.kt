package org.gitanimals.render.infra

import com.github.benmanes.caffeine.cache.Caffeine
import org.springframework.cache.CacheManager
import org.springframework.cache.caffeine.CaffeineCacheManager
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary
import kotlin.time.Duration.Companion.hours
import kotlin.time.toJavaDuration

@Configuration
class CacheConfigurer {

    @Bean
    @Primary
    fun cacheManager(caffeine: Caffeine<Any, Any>): CacheManager {
        val caffeineCacheManager = CaffeineCacheManager()
        caffeineCacheManager.setCaffeine(caffeine)
        // 리캡은 항목 하나가 1년치 일별 기여를 담고 인증 없이 조회되므로 개수 상한을 둔다.
        caffeineCacheManager.registerCustomCache(
            RECAP_CACHE,
            Caffeine.newBuilder()
                .expireAfterWrite(1.hours.toJavaDuration())
                .maximumSize(RECAP_CACHE_MAXIMUM_SIZE)
                .build(),
        )
        return caffeineCacheManager
    }

    @Bean
    fun caffeineConfig(): Caffeine<Any, Any> =
        Caffeine.newBuilder().expireAfterWrite(1.hours.toJavaDuration())

    companion object {
        private const val RECAP_CACHE = "recap_cache"
        private const val RECAP_CACHE_MAXIMUM_SIZE = 5_000L
    }
}
