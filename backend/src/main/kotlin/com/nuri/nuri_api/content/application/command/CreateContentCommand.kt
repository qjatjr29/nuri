package com.nuri.nuri_api.content.application.command

import com.nuri.nuri_api.content.domain.ContentType

data class CreateContentCommand(
    val channelId: Long,
    val title: String,
    val description: String?,
    val contentType: ContentType,
)