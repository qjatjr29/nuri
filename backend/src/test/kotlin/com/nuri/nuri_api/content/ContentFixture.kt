package com.nuri.nuri_api.content

import com.nuri.nuri_api.content.domain.Content
import com.nuri.nuri_api.content.domain.ContentType

object ContentFixture {
    fun create(
        channelId: Long,
        title: String = "제목",
        description: String? = "설명",
        contentType: ContentType = ContentType.IMAGE,
    ) = Content.create(channelId, title, description, contentType)
}