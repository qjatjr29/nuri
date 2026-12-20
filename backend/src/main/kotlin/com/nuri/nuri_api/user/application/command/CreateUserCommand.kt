package com.nuri.nuri_api.user.application.command

import com.nuri.nuri_api.user.domain.UserRole

data class CreateUserCommand(
    val email: String,
    val rawPassword: String,
    val nickname: String,
    val role: UserRole,
    val profileImageUrl: String? = null,
)