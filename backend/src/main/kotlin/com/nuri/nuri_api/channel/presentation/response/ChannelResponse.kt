package com.nuri.nuri_api.channel.presentation.response

import com.nuri.nuri_api.channel.application.result.ChannelInfo

data class ChannelResponse(
    val id: Long,
    val name: String,
    val slug: String,
    val description: String?,
    val bannerImageUrl: String?,
) {
    companion object {
        fun from(info: ChannelInfo) = ChannelResponse(
            id = info.id,
            name = info.name,
            slug = info.slug,
            description = info.description,
            bannerImageUrl = info.bannerImageUrl,
        )
    }
}