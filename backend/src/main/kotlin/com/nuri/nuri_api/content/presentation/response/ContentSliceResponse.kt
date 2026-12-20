package com.nuri.nuri_api.content.presentation.response

import com.nuri.nuri_api.content.application.result.ContentSlice

data class ContentSliceResponse(
    val items: List<ContentResponse>,
    val hasNext: Boolean,
) {
    companion object {
        fun from(slice: ContentSlice) =
            ContentSliceResponse(slice.items.map(ContentResponse::from), slice.hasNext)
    }
}