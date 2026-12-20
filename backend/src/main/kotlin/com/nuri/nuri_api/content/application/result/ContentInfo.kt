package com.nuri.nuri_api.content.application.result

import com.nuri.nuri_api.content.domain.Content
import com.nuri.nuri_api.content.domain.ContentStatus
import com.nuri.nuri_api.content.domain.ContentType
import java.time.Instant

data class ContentInfo(
    val id: Long,
    val channelId: Long,
    val title: String,
    val description: String?,
    val contentType: ContentType,
    val status: ContentStatus,
    val publishedAt: Instant?,
) {
    companion object {
        fun from(content: Content) = ContentInfo(
            id = requireNotNull(content.id),
            channelId = content.channelId,
            title = content.title,
            description = content.description,
            contentType = content.contentType,
            status = content.status,
            publishedAt = content.publishedAt,
        )
    }
}