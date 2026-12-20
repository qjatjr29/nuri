package com.nuri.nuri_api.channel.presentation

import com.nuri.nuri_api.channel.application.ChannelService
import com.nuri.nuri_api.channel.presentation.response.ChannelResponse
import com.nuri.nuri_api.common.response.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/channels")
class ChannelController(
    private val channelService: ChannelService,
) {

    @GetMapping("/{channelId}")
    fun getChannel(@PathVariable channelId: Long): ApiResponse<ChannelResponse> =
        ApiResponse.ok(ChannelResponse.from(channelService.getChannel(channelId)))

    @GetMapping("/slug/{slug}")
    fun getChannelBySlug(@PathVariable slug: String): ApiResponse<ChannelResponse> =
        ApiResponse.ok(ChannelResponse.from(channelService.getChannelBySlug(slug)))
}