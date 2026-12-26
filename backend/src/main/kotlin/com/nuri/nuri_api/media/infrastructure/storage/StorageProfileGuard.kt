package com.nuri.nuri_api.media.infrastructure.storage

import jakarta.annotation.PostConstruct
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.env.Environment
import org.springframework.core.env.Profiles
import org.springframework.stereotype.Component

@Component
class StorageProfileGuard(
    @Value("\${nuri.storage.type:}") private val type: String,
    private val environment: Environment,
) {

    @PostConstruct
    fun validate() {
        val isProduction = environment.acceptsProfiles(Profiles.of("prod | production"))

        check(!(isProduction && type == "memory")) {
            "운영 프로필에서는 nuri.storage.type=memory 를 사용할 수 없습니다."
        }
    }
}