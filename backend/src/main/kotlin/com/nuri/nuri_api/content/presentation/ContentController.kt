package com.nuri.nuri_api.content.presentation

import com.nuri.nuri_api.common.response.ApiResponse
import com.nuri.nuri_api.content.application.ContentService
import com.nuri.nuri_api.content.presentation.response.ContentResponse
import com.nuri.nuri_api.content.presentation.response.ContentSliceResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
class ContentController(
    private val contentService: ContentService,
) {

    @GetMapping("/api/contents/{contentId}")
    fun getContent(@PathVariable contentId: Long): ApiResponse<ContentResponse> =
        ApiResponse.ok(ContentResponse.from(contentService.getPublishedContent(contentId)))

    @GetMapping("/api/channels/{channelId}/contents")
    fun getChannelContents(
        @PathVariable channelId: Long,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): ApiResponse<ContentSliceResponse> =
        ApiResponse.ok(
            ContentSliceResponse.from(contentService.getPublishedContentsByChannel(channelId, page, size))
        )
}