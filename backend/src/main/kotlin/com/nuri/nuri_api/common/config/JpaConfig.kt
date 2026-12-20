package com.nuri.nuri_api.common.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.domain.AuditorAware
import org.springframework.data.jpa.repository.config.EnableJpaAuditing
import java.util.*

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
class JpaConfig {

    // TODO: 인증 구현 전 - 행위자 없음(null). 이후 SecurityContext의 사용자 ID를 반환하도록 교체
    @Bean
    fun auditorProvider(): AuditorAware<Long> = AuditorAware { Optional.empty() }
}