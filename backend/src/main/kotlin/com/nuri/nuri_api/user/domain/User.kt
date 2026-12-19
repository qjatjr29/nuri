package com.nuri.nuri_api.user.domain

import com.nuri.nuri_api.common.entity.BaseEntity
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
        require(nickname.isNotBlank() && nickname.length <= 50) { "nickname must be 1..50 chars" }
        this.nickname = nickname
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
        ): User {
            require(nickname.isNotBlank() && nickname.length <= 50) { "nickname must be 1..50 chars" }
            return User(
                email = email.trim().lowercase(),
                passwordHash = passwordHash,
                nickname = nickname,
                role = role,
                profileImageUrl = profileImageUrl,
            )
        }
    }
}