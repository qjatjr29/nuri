package com.nuri.nuri_api.channel.domain

import com.nuri.nuri_api.common.entity.BaseEntity
import com.nuri.nuri_api.common.exception.BusinessException
import jakarta.persistence.*

@Entity
@Table(name = "channels")
class Channel private constructor(
    creatorId: Long,
    name: String,
    slug: String,
    description: String?,
    bannerImageUrl: String?,
) : BaseEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    @Column(name = "creator_id", nullable = false, updatable = false, unique = true)
    var creatorId: Long = creatorId
        protected set

    @Column(nullable = false, length = 100)
    var name: String = name
        protected set

    @Column(nullable = false, length = 100, unique = true, updatable = false)
    var slug: String = slug
        protected set

    @Column
    var description: String? = description
        protected set

    @Column(name = "banner_image_url", length = 2048)
    var bannerImageUrl: String? = bannerImageUrl
        protected set

    fun updateInfo(name: String, description: String?, bannerImageUrl: String?) {
        this.name = validName(name)
        this.description = description
        this.bannerImageUrl = bannerImageUrl
    }

    companion object {
        private val SLUG_PATTERN = Regex("^[a-z0-9]+(-[a-z0-9]+)*$")
        private val RESERVED_SLUGS = setOf(
            "admin", "api", "login", "logout", "signup", "settings", "static", "assets", "www", "nuri",
        )

        fun create(
            creatorId: Long,
            name: String,
            slug: String,
            description: String? = null,
            bannerImageUrl: String? = null,
        ): Channel {
            val normalized = slug.trim().lowercase()
            if (normalized.length !in 3..50 || !SLUG_PATTERN.matches(normalized)) {
                throw BusinessException(ChannelErrorCode.INVALID_SLUG)
            }
            if (normalized in RESERVED_SLUGS) {
                throw BusinessException(ChannelErrorCode.RESERVED_SLUG)
            }
            return Channel(creatorId, validName(name), normalized, description, bannerImageUrl)
        }

        private fun validName(name: String): String {
            val trimmed = name.trim()
            if (trimmed.isEmpty() || trimmed.length > 100) {
                throw BusinessException(ChannelErrorCode.INVALID_NAME)
            }
            return trimmed
        }
    }
}