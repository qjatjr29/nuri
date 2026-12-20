package com.nuri.nuri_api.content.application.result

data class ContentSlice(
    val items: List<ContentInfo>,
    val hasNext: Boolean,
)