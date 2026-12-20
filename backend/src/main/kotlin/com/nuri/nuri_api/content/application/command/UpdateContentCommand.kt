package com.nuri.nuri_api.content.application.command

data class UpdateContentCommand(
    val title: String,
    val description: String?,
)