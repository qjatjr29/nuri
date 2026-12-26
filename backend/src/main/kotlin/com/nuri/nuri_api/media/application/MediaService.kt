package com.nuri.nuri_api.media.application

import com.nuri.nuri_api.common.exception.BusinessException
import com.nuri.nuri_api.content.application.ContentService
import com.nuri.nuri_api.content.application.result.ContentInfo
import com.nuri.nuri_api.content.domain.ContentStatus
import com.nuri.nuri_api.media.application.command.InitiateUploadCommand
import com.nuri.nuri_api.media.application.port.MediaStoragePort
import com.nuri.nuri_api.media.application.port.PresignedUpload
import com.nuri.nuri_api.media.application.port.UploadUrlRequest
import com.nuri.nuri_api.media.application.result.UploadInitiation
import com.nuri.nuri_api.media.domain.*
import com.nuri.nuri_api.media.infrastructure.MediaProperties
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.util.*

@Service
class MediaService(
    private val contentService: ContentService,
    private val mediaAssetRepository: MediaAssetRepository,
    private val uploadSessionRepository: UploadSessionRepository,
    private val uploadPolicy: MediaUploadPolicy,
    private val storage: MediaStoragePort,
    private val properties: MediaProperties,
    private val clock: Clock,
) {

    @Transactional
    fun initiateUpload(requesterId: Long, command: InitiateUploadCommand): UploadInitiation {
        val content = getUploadableContent(requesterId, command.contentId)

        val validated = uploadPolicy.validate(
            contentType = content.contentType,
            mimeType = command.mimeType,
            fileSize = command.fileSize,
        )

        ensureWithinCountLimit(content)

        val now = clock.instant()
        val storageKey = createStorageKey(content.id, validated.extension)
        val displayOrder = findNextDisplayOrder(content.id)

        val asset = createMediaAsset(
            content = content,
            storageKey = storageKey,
            mimeType = validated.mimeType,
            fileSize = command.fileSize,
            displayOrder = displayOrder,
        )

        val session = createUploadSession(mediaAssetId = requireNotNull(asset.id), now = now)
        val upload = issueUploadUrl(storageKey = storageKey, mimeType = validated.mimeType, fileSize = command.fileSize)

        return UploadInitiation(
            uploadSessionId = requireNotNull(session.id),
            mediaAssetId = requireNotNull(asset.id),
            upload = upload,
            sessionExpiresAt = session.expiresAt,
        )
    }

    private fun getUploadableContent(
        requesterId: Long,
        contentId: Long,
    ): ContentInfo {
        val content = contentService.getContentForOwner(requesterId = requesterId, contentId = contentId)
        if (content.status == ContentStatus.PUBLISHED) {
            throw BusinessException(MediaErrorCode.MEDIA_LOCKED_BY_PUBLISHED_CONTENT)
        }
        return content
    }

    private fun ensureWithinCountLimit(content: ContentInfo) {
        val confirmedCount =
            mediaAssetRepository.countByContentIdAndAssetRoleAndStatusIn(
                contentId = content.id,
                assetRole = AssetRole.ORIGINAL,
                statuses = MediaAssetStatus.CONFIRMED,
            )

        val maxOriginalCount =
            uploadPolicy.maxOriginalAssetCount(content.contentType)

        if (confirmedCount >= maxOriginalCount) {
            throw BusinessException(MediaErrorCode.MEDIA_COUNT_EXCEEDED)
        }
    }

    private fun findNextDisplayOrder(contentId: Long): Int {
        return (mediaAssetRepository.findMaxDisplayOrder(
            contentId = contentId,
            role = AssetRole.ORIGINAL,
        ) ?: -1) + 1
    }

    private fun createMediaAsset(
        content: ContentInfo,
        storageKey: String,
        mimeType: String,
        fileSize: Long,
        displayOrder: Int,
    ): MediaAsset {
        return mediaAssetRepository.save(
            MediaAsset.createOriginal(
                contentId = content.id,
                storageKey = storageKey,
                mimeType = mimeType,
                declaredFileSize = fileSize,
                displayOrder = displayOrder,
            ),
        )
    }

    private fun createUploadSession(
        mediaAssetId: Long,
        now: Instant,
    ): UploadSession {
        val expiresAt = now.plus(properties.uploadSessionTtl)

        return uploadSessionRepository.save(
            UploadSession.initiate(mediaAssetId = mediaAssetId, expiresAt = expiresAt)
        )
    }

    private fun issueUploadUrl(
        storageKey: String,
        mimeType: String,
        fileSize: Long,
    ): PresignedUpload {
        return try {
            storage.createUploadUrl(
                UploadUrlRequest(
                    storageKey = storageKey,
                    contentType = mimeType,
                    contentLength = fileSize,
                    expiresIn = properties.presignedUrlTtl,
                ),
            )
        } catch (e: MediaStorageException) {
            throw BusinessException(MediaErrorCode.MEDIA_STORAGE_ERROR, cause = e)
        }
    }

    private fun createStorageKey(contentId: Long, extension: String, ): String =
        "media/$contentId/${UUID.randomUUID()}.$extension"
}