package com.nuri.nuri_api.media.application.command

data class InitiateUploadCommand(
    val contentId: Long,
    val mimeType: String,
    val fileSize: Long,
)