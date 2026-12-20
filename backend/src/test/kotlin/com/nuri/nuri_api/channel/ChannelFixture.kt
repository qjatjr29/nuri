package com.nuri.nuri_api.channel

import com.nuri.nuri_api.channel.domain.Channel

object ChannelFixture {
    fun create(
        creatorId: Long,
        slug: String = "my-channel",
        name: String = "내 채널",
    ) = Channel.create(creatorId = creatorId, name = name, slug = slug)
}