package com.nuri.nuri_api.content.presentation.response

import com.nuri.nuri_api.content.application.result.ContentInfo
import com.nuri.nuri_api.content.domain.ContentType
import java.time.Instant

data class ContentResponse(
    val id: Long,
    val channelId: Long,
    val title: String,
    val description: String?,
    val contentType: ContentType,
    val publishedAt: Instant?,
) {
    companion object {
        fun from(info: ContentInfo) = ContentResponse(
            info.id, info.channelId, info.title, info.description, info.contentType, info.publishedAt,
        )
    }
}