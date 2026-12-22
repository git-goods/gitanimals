package org.gitanimals.supports.recap

import com.github.benmanes.caffeine.cache.Caffeine
import org.springframework.cache.CacheManager
import org.springframework.cache.caffeine.CaffeineCacheManager
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import kotlin.time.Duration.Companion.hours
import kotlin.time.toJavaDuration

@Configuration
class RecapCacheConfigurer {

    // 항목 하나가 1년치 일별 기여를 담고 인증 없이 조회되므로 개수 상한을 둔다.
    @Bean
    fun recapCacheManager(): CacheManager {
        val caffeineCacheManager = CaffeineCacheManager()
        caffeineCacheManager.setCaffeine(
            Caffeine.newBuilder()
                .expireAfterWrite(1.hours.toJavaDuration())
                .maximumSize(5_000)
        )
        return caffeineCacheManager
    }
}
