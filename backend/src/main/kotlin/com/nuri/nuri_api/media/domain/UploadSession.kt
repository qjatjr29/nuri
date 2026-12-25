package com.nuri.nuri_api.media.domain

import com.nuri.nuri_api.common.entity.BaseEntity
import com.nuri.nuri_api.common.exception.BusinessException
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "upload_sessions")
class UploadSession private constructor(
    mediaAssetId: Long,
    expiresAt: Instant,
) : BaseEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    @Column(name = "media_asset_id", nullable = false, updatable = false)
    var mediaAssetId: Long = mediaAssetId
        protected set

    /** 멀티파트 업로드의 uploadId. 단일 PUT에서는 비어 있다. */
    @Column(name = "provider_upload_id", length = 255)
    var providerUploadId: String? = null
        protected set

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: UploadSessionStatus = UploadSessionStatus.INITIATED
        protected set

    @Column(name = "expires_at", nullable = false)
    var expiresAt: Instant = expiresAt
        protected set

    @Column(name = "completed_at")
    var completedAt: Instant? = null
        protected set

    fun isActive(): Boolean = status.isActive

    /** 만료 시각 정각까지는 유효하고, 그 이후부터 만료다. */
    fun isExpired(now: Instant): Boolean = now.isAfter(expiresAt)

    fun markInProgress() = transitionTo(UploadSessionStatus.IN_PROGRESS)

    fun complete(now: Instant) {
        transitionTo(UploadSessionStatus.COMPLETED)
        this.completedAt = now
    }

    fun abort() = transitionTo(UploadSessionStatus.ABORTED)

    fun expire() = transitionTo(UploadSessionStatus.EXPIRED)

    fun fail() = transitionTo(UploadSessionStatus.FAILED)

    private fun transitionTo(next: UploadSessionStatus) {
        if (!status.canTransitionTo(next)) {
            throw BusinessException(
                MediaErrorCode.INVALID_UPLOAD_STATUS_TRANSITION,
                "현재 상태 $status 에서는 $next 상태로 변경할 수 없습니다.",
            )
        }
        this.status = next
    }

    companion object {
        fun initiate(mediaAssetId: Long, expiresAt: Instant) = UploadSession(mediaAssetId, expiresAt)
    }
}