package com.nuri.nuri_api.media.application.port

import java.time.Duration
import java.time.Instant

data class UploadUrlRequest(
    val storageKey: String,
    val contentType: String,
    val contentLength: Long,
    val expiresIn: Duration,
)

//data class PresignedUpload(
//    val url: String,
//    val requiredHeaders: Map<String, String>,
//)

data class PresignedUpload(
    val url: String,
    val method: String,
    val headers: Map<String, String>,
    /** URL의 만료 시각 (업로드 세션의 만료 시각과 다르다) */
    val expiresAt: Instant,
)

data class StorageObjectMetadata(
    val contentLength: Long,
    val contentType: String,
)

interface MediaStoragePort {

    fun createUploadUrl(request: UploadUrlRequest): PresignedUpload

    /** 객체가 없으면 null. HEAD 요청 한 번으로 존재 여부와 정보를 함께 확인한다. */
    fun getObjectMetadata(storageKey: String): StorageObjectMetadata?

    fun deleteObject(storageKey: String)
}