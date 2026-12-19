package com.nuri.nuri_api.user.application.result

import com.nuri.nuri_api.user.domain.User
import com.nuri.nuri_api.user.domain.UserRole

data class UserInfo(
    val id: Long,
    val email: String,
    val nickname: String,
    val role: UserRole,
    val profileImageUrl: String?,
) {
    companion object {
        fun from(user: User) = UserInfo(
            id = requireNotNull(user.id),
            email = user.email,
            nickname = user.nickname,
            role = user.role,
            profileImageUrl = user.profileImageUrl,
        )
    }
}