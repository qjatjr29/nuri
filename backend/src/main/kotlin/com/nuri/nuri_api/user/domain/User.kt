package com.nuri.nuri_api.user.domain

import com.nuri.nuri_api.common.entity.BaseEntity
import com.nuri.nuri_api.common.exception.BusinessException
import jakarta.persistence.*

@Entity
@Table(name = "users")
class User private constructor(
    email: String,
    passwordHash: String,
    nickname: String,
    role: UserRole,
    profileImageUrl: String?,
) : BaseEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    @Column(nullable = false, unique = true)
    var email: String = email
        protected set

    @Column(name = "password_hash", nullable = false)
    var passwordHash: String = passwordHash
        protected set

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var role: UserRole = role
        protected set

    @Column(nullable = false, length = 50)
    var nickname: String = nickname
        protected set

    @Column(name = "profile_image_url", length = 2048)
    var profileImageUrl: String? = profileImageUrl
        protected set

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: UserStatus = UserStatus.ACTIVE
        protected set

    fun changeNickname(nickname: String) {
        this.nickname = validNickname(nickname)
    }

    fun changeProfileImage(url: String?) {
        this.profileImageUrl = url
    }

    companion object {
        fun create(
            email: String,
            passwordHash: String,
            nickname: String,
            role: UserRole,
            profileImageUrl: String? = null,
        ): User = User(
            email = email.trim().lowercase(),
            passwordHash = passwordHash,
            nickname = validNickname(nickname),
            role = role,
            profileImageUrl = profileImageUrl,
        )

        private fun validNickname(nickname: String): String {
            val trimmed = nickname.trim()
            if (trimmed.isEmpty() || trimmed.length > 50) {
                throw BusinessException(UserErrorCode.INVALID_NICKNAME)
            }
            return trimmed
        }
    }
}