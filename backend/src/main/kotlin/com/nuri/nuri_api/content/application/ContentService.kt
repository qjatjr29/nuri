package com.nuri.nuri_api.content.application

import com.nuri.nuri_api.channel.application.ChannelService
import com.nuri.nuri_api.common.exception.BusinessException
import com.nuri.nuri_api.content.application.command.CreateContentCommand
import com.nuri.nuri_api.content.application.command.UpdateContentCommand
import com.nuri.nuri_api.content.application.port.MediaReadinessChecker
import com.nuri.nuri_api.content.application.result.ContentInfo
import com.nuri.nuri_api.content.application.result.ContentSlice
import com.nuri.nuri_api.content.domain.Content
import com.nuri.nuri_api.content.domain.ContentErrorCode
import com.nuri.nuri_api.content.domain.ContentRepository
import com.nuri.nuri_api.content.domain.ContentStatus
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant

@Service
@Transactional
class ContentService(
    private val contentRepository: ContentRepository,
    private val channelService: ChannelService,
    private val mediaReadinessChecker: MediaReadinessChecker,
    private val clock: Clock,
) {

    fun createContent(requesterId: Long, command: CreateContentCommand): ContentInfo {
        verifyChannelOwner(requesterId, command.channelId)

        val content = Content.create(
            channelId = command.channelId,
            title = command.title,
            description = command.description,
            contentType = command.contentType,
        )
        return ContentInfo.from(contentRepository.save(content))
    }

    fun updateContent(requesterId: Long, contentId: Long, command: UpdateContentCommand): ContentInfo {
        val content = getOwnedContent(requesterId, contentId)
        content.updateInfo(command.title, command.description)
        return ContentInfo.from(content)
    }

    fun publishContent(requesterId: Long, contentId: Long): ContentInfo {
        val content = getOwnedContent(requesterId, contentId)

        content.ensurePublishable() // 1. 상태 전이 가능 여부
        if (!mediaReadinessChecker.isReady(contentId, content.contentType)) { // 2. 미디어 준비 여부
            throw BusinessException(ContentErrorCode.CONTENT_MEDIA_NOT_READY)
        }
        content.publish(Instant.now(clock)) // 3. 발행

        return ContentInfo.from(content)
    }

    @Transactional
    fun unpublishContent(requesterId: Long, contentId: Long): ContentInfo {
        val content = getOwnedContent(requesterId, contentId)
        content.unpublish()
        return ContentInfo.from(content)
    }

    fun deleteContent(requesterId: Long, contentId: Long) {
        getOwnedContent(requesterId, contentId).delete()
    }

    @Transactional(readOnly = true)
    fun getPublishedContent(contentId: Long): ContentInfo =
        contentRepository.findByIdAndStatus(contentId, ContentStatus.PUBLISHED)
            ?.let(ContentInfo::from)
            ?: throw BusinessException(ContentErrorCode.CONTENT_NOT_FOUND)

    @Transactional(readOnly = true)
    fun getContentForOwner(requesterId: Long, contentId: Long): ContentInfo =
        ContentInfo.from(getOwnedContent(requesterId, contentId))

    @Transactional(readOnly = true)
    fun getPublishedContentsByChannel(channelId: Long, page: Int, size: Int): ContentSlice {
        channelService.getChannel(channelId) // 없으면 CHANNEL_NOT_FOUND

        val pageable = PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, MAX_PAGE_SIZE))
        val slice = contentRepository.findByChannelIdAndStatusOrderByPublishedAtDescIdDesc(
            channelId, ContentStatus.PUBLISHED, pageable,
        )
        return ContentSlice(slice.content.map(ContentInfo::from), slice.hasNext())
    }

    // 삭제된 콘텐츠는 없는 것으로 취급 (도메인의 상태 전이 검증과는 별개의 이중 방어)
    private fun getOwnedContent(requesterId: Long, contentId: Long): Content {
        val content = contentRepository.findByIdAndStatusNot(contentId, ContentStatus.DELETED)
            ?: throw BusinessException(ContentErrorCode.CONTENT_NOT_FOUND)
        verifyChannelOwner(requesterId, content.channelId)
        return content
    }

    private fun verifyChannelOwner(requesterId: Long, channelId: Long) {
        val channel = channelService.getChannel(channelId) // 없으면 CHANNEL_NOT_FOUND
        if (channel.creatorId != requesterId) {
            throw BusinessException(ContentErrorCode.NOT_CONTENT_OWNER)
        }
    }

    companion object {
        private const val MAX_PAGE_SIZE = 50
    }
}