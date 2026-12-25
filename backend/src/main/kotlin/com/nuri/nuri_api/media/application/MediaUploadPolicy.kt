package com.nuri.nuri_api.media.application

import com.nuri.nuri_api.common.exception.BusinessException
import com.nuri.nuri_api.content.domain.ContentType
import com.nuri.nuri_api.media.application.dto.ValidatedUpload
import com.nuri.nuri_api.media.domain.AssetRole
import com.nuri.nuri_api.media.domain.MediaAsset
import com.nuri.nuri_api.media.domain.MediaAssetStatus
import com.nuri.nuri_api.media.domain.MediaErrorCode
import com.nuri.nuri_api.media.infrastructure.MediaProperties
import org.springframework.stereotype.Component

@Component
class MediaUploadPolicy(private val properties: MediaProperties) {

    // 콘텐츠 유형별 허용 MIME → 저장할 확장자 (코드로 관리)
    private val allowed: Map<ContentType, Map<String, String>> = mapOf(
        ContentType.IMAGE to mapOf("image/jpeg" to "jpg", "image/png" to "png", "image/webp" to "webp"),
        ContentType.VIDEO to mapOf("video/mp4" to "mp4"),
    )

    fun validate(contentType: ContentType, mimeType: String, fileSize: Long): ValidatedUpload {
        val mime = mimeType.trim().lowercase()
        val extension = allowed.getValue(contentType)[mime]
            ?: throw BusinessException(MediaErrorCode.INVALID_MEDIA_TYPE)
        if (fileSize <= 0) throw BusinessException(MediaErrorCode.INVALID_MEDIA_ASSET, "파일 크기가 올바르지 않습니다.")
        if (fileSize > maxSizeOf(contentType)) throw BusinessException(MediaErrorCode.MEDIA_SIZE_EXCEEDED)
        return ValidatedUpload(mime, extension)
    }

    fun maxSizeOf(contentType: ContentType): Long = when (contentType) {
        ContentType.IMAGE -> properties.maxImageSize.toBytes()
        ContentType.VIDEO -> properties.maxSingleVideoSize.toBytes()
    }

    /** 콘텐츠당 ORIGINAL 최대 개수.
     * 영상의 경우는 일단 1개
     */
    fun maxOriginalAssetCount(contentType: ContentType): Int = when (contentType) {
        ContentType.IMAGE -> properties.maxImagesPerContent
        ContentType.VIDEO -> 1
    }

    fun isReadyForPublishing(assets: List<MediaAsset>): Boolean {
        val confirmedOriginals = assets.filter {
            it.assetRole == AssetRole.ORIGINAL && it.status in MediaAssetStatus.CONFIRMED
        }

        if (confirmedOriginals.isEmpty()) return false

        return confirmedOriginals.all {
            it.status == MediaAssetStatus.READY
        }
    }
}