package com.nuri.nuri_api.content.domain

import com.nuri.nuri_api.common.entity.BaseEntity
import com.nuri.nuri_api.common.exception.BusinessException
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "contents")
class Content private constructor(
    channelId: Long,
    title: String,
    description: String?,
    contentType: ContentType,
) : BaseEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    @Column(name = "channel_id", nullable = false, updatable = false)
    var channelId: Long = channelId
        protected set

    @Column(nullable = false, length = 200)
    var title: String = title
        protected set

    @Column
    var description: String? = description
        protected set

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, updatable = false, length = 20)
    var contentType: ContentType = contentType
        protected set

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: ContentStatus = ContentStatus.DRAFT
        protected set

    /** 가장 최근에 발행된 시각. 발행 취소 시에는 유지하고, 재발행하면 갱신한다. */
    @Column(name = "published_at")
    var publishedAt: Instant? = null
        protected set

    fun updateInfo(title: String, description: String?) {
        if (status == ContentStatus.DELETED) {
            throw BusinessException(ContentErrorCode.INVALID_STATUS_TRANSITION, "삭제된 콘텐츠는 수정할 수 없습니다.")
        }
        this.title = validTitle(title)
        this.description = description
    }

    fun publish(now: Instant) {
        transitionTo(ContentStatus.PUBLISHED)
        this.publishedAt = now
    }

    fun ensurePublishable() = ensureCanTransitionTo(ContentStatus.PUBLISHED)

    fun unpublish() = transitionTo(ContentStatus.UNPUBLISHED)

    fun delete() = transitionTo(ContentStatus.DELETED)

    companion object {
        fun create(
            channelId: Long,
            title: String,
            description: String?,
            contentType: ContentType,
        ): Content = Content(channelId, validTitle(title), description, contentType)

        private fun validTitle(title: String): String {
            val trimmed = title.trim()
            if (trimmed.isEmpty() || trimmed.length > 200) {
                throw BusinessException(ContentErrorCode.INVALID_CONTENT_TITLE) as Throwable
            }
            return trimmed
        }
    }

    private fun transitionTo(next: ContentStatus) {
        ensureCanTransitionTo(next)
        this.status = next
    }

    private fun ensureCanTransitionTo(next: ContentStatus) {
        if (!status.canTransitionTo(next)) {
            throw BusinessException(
                ContentErrorCode.INVALID_STATUS_TRANSITION,
                "현재 상태 $status 에서는 $next 상태로 변경할 수 없습니다.",
            )
        }
    }
}