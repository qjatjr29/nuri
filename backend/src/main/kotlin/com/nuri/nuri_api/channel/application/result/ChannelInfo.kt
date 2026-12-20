package com.nuri.nuri_api.channel.application.result

import com.nuri.nuri_api.channel.domain.Channel

data class ChannelInfo(
    val id: Long,
    val creatorId: Long,
    val name: String,
    val slug: String,
    val description: String?,
    val bannerImageUrl: String?,
) {
    companion object {
        fun from(channel: Channel) = ChannelInfo(
            id = requireNotNull(channel.id),
            creatorId = channel.creatorId,
            name = channel.name,
            slug = channel.slug,
            description = channel.description,
            bannerImageUrl = channel.bannerImageUrl,
        )
    }
}