package com.nuri.nuri_api.channel.application.command

data class CreateChannelCommand(
    val creatorId: Long,
    val name: String,
    val slug: String,
    val description: String? = null,
    val bannerImageUrl: String? = null,
)