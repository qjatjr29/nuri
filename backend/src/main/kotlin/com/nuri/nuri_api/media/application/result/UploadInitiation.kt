package com.nuri.nuri_api.media.application.result

import com.nuri.nuri_api.media.application.port.PresignedUpload
import java.time.Instant

data class UploadInitiation(
    val uploadSessionId: Long,
    val mediaAssetId: Long,
    val upload: PresignedUpload,
    val sessionExpiresAt: Instant,
)