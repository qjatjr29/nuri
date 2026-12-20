package com.nuri.nuri_api.user

import com.nuri.nuri_api.user.domain.User
import com.nuri.nuri_api.user.domain.UserRole

object UserFixture {
    fun create(
        email: String = "creator@example.com",
        nickname: String = "creator",
        role: UserRole = UserRole.CREATOR,
    ) = User.create(
        email = email,
        passwordHash = "hash",
        nickname = nickname,
        role = role,
    )
}