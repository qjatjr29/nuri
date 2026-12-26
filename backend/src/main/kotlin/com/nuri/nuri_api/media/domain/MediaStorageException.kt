package com.nuri.nuri_api.media.domain

class MediaStorageException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)