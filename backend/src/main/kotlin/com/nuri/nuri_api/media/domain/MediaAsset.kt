package com.nuri.nuri_api.media.domain

import com.nuri.nuri_api.common.entity.BaseEntity
import com.nuri.nuri_api.common.exception.BusinessException
import jakarta.persistence.*
import java.util.*

@Entity
@Table(name = "media_assets")
class MediaAsset private constructor(
    contentId: Long,
    assetRole: AssetRole,
    sourceAssetId: Long?,
    displayOrder: Int,
    storageKey: String,
    mimeType: String,
    fileSize: Long?,
) : BaseEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    @Column(name = "content_id", nullable = false, updatable = false)
    var contentId: Long = contentId
        protected set

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_role", nullable = false, updatable = false, length = 30)
    var assetRole: AssetRole = assetRole
        protected set

    @Column(name = "source_asset_id", updatable = false)
    var sourceAssetId: Long? = sourceAssetId
        protected set

    @Column(name = "display_order", nullable = false)
    var displayOrder: Int = displayOrder
        protected set

    @Column(name = "storage_key", nullable = false, unique = true, updatable = false, length = 1024)
    var storageKey: String = storageKey
        protected set

    @Column(name = "mime_type", nullable = false, length = 100)
    var mimeType: String = mimeType
        protected set

    /** 생성 시에는 선언된 크기, 업로드 완료 시 Storage의 실제 크기로 덮어쓴다. 파생 에셋은 처리 후 기록한다. */
    @Column(name = "file_size")
    var fileSize: Long? = fileSize
        protected set

    @Column
    var width: Int? = null
        protected set

    @Column
    var height: Int? = null
        protected set

    @Column(name = "duration_seconds")
    var durationSeconds: Int? = null
        protected set

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: MediaAssetStatus = MediaAssetStatus.PENDING
        protected set

    fun markUploading() = transitionTo(MediaAssetStatus.UPLOADING)

    fun markUploaded(actualFileSize: Long) {
        val validSize = validFileSize(actualFileSize)
        transitionTo(MediaAssetStatus.UPLOADED)
        this.fileSize = validSize
    }

    fun markProcessing() = transitionTo(MediaAssetStatus.PROCESSING)

    fun markReady() = transitionTo(MediaAssetStatus.READY)

    fun markFailed() = transitionTo(MediaAssetStatus.FAILED)

    private fun transitionTo(next: MediaAssetStatus) {
        if (!status.canTransitionTo(next)) {
            throw BusinessException(
                MediaErrorCode.INVALID_MEDIA_STATUS_TRANSITION,
                "현재 상태 $status 에서는 $next 상태로 변경할 수 없습니다.",
            )
        }
        this.status = next
    }

    companion object {
        fun createOriginal(
            contentId: Long,
            storageKey: String,
            mimeType: String,
            declaredFileSize: Long,
            displayOrder: Int,
        ): MediaAsset {
            validateCommon(contentId, storageKey, mimeType, displayOrder)
            return MediaAsset(
                contentId, AssetRole.ORIGINAL, null, displayOrder,
                storageKey, mimeType.trim().lowercase(Locale.ROOT), validFileSize(declaredFileSize),
            )
        }

        fun createDerived(
            contentId: Long,
            assetRole: AssetRole,
            sourceAssetId: Long,
            storageKey: String,
            mimeType: String,
            displayOrder: Int = 0,
        ): MediaAsset {
            if (assetRole == AssetRole.ORIGINAL) throw invalid("assetRole")
            if (sourceAssetId <= 0) throw invalid("sourceAssetId")
            validateCommon(contentId, storageKey, mimeType, displayOrder)
            return MediaAsset(
                contentId, assetRole, sourceAssetId, displayOrder,
                storageKey, mimeType.trim().lowercase(Locale.ROOT), null,
            )
        }

        // 식별자의 존재 여부와 같은 콘텐츠 소속 여부는 서비스(application)가 검증한다
        private fun validateCommon(contentId: Long, storageKey: String, mimeType: String, displayOrder: Int) {
            if (contentId <= 0) throw invalid("contentId")
            if (storageKey.isBlank() || storageKey.length > 1024) throw invalid("storageKey")
            if (mimeType.isBlank() || mimeType.length > 100) throw invalid("mimeType")
            if (displayOrder < 0) throw invalid("displayOrder")
        }

        private fun validFileSize(size: Long): Long {
            if (size <= 0) throw invalid("fileSize")
            return size
        }

        private fun invalid(field: String) =
            BusinessException(MediaErrorCode.INVALID_MEDIA_ASSET, "미디어 정보가 올바르지 않습니다: $field")
    }
}