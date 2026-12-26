package com.nuri.nuri_api.media.infrastructure.storage

import com.nuri.nuri_api.media.application.port.MediaStoragePort
import com.nuri.nuri_api.media.application.port.PresignedUpload
import com.nuri.nuri_api.media.application.port.StorageObjectMetadata
import com.nuri.nuri_api.media.application.port.UploadUrlRequest
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import java.time.Clock
import java.util.concurrent.ConcurrentHashMap

@Component
@ConditionalOnProperty(prefix = "nuri.storage", name = ["type"], havingValue = "memory")
class InMemoryMediaStorage(private val clock: Clock) : MediaStoragePort {

    private val objects = ConcurrentHashMap<String, StorageObjectMetadata>()

//    override fun createUploadUrl(
//        request: UploadUrlRequest,
//    ): PresignedUpload {
//        val token = UUID.randomUUID()
//
//        return PresignedUpload(
//            url = "memory://upload/$token",
//            requiredHeaders = mapOf(
//                "Content-Type" to request.contentType,
//            ),
//        )
//    }


    override fun createUploadUrl(request: UploadUrlRequest) = PresignedUpload(
        url = "http://localhost/in-memory-storage/${request.storageKey}",
        method = "PUT",
        headers = mapOf("Content-Type" to request.contentType),
        expiresAt = clock.instant().plus(request.expiresIn),
    )

    override fun getObjectMetadata(storageKey: String): StorageObjectMetadata? = objects[storageKey]

    override fun deleteObject(storageKey: String) {
        objects.remove(storageKey)
    }

    fun putObject(storageKey: String, contentLength: Long, contentType: String) {
        objects[storageKey] = StorageObjectMetadata(contentLength, contentType)
    }
}