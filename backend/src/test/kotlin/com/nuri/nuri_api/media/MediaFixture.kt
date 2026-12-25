package com.nuri.nuri_api.media

import com.nuri.nuri_api.media.domain.AssetRole
import com.nuri.nuri_api.media.domain.MediaAsset
import com.nuri.nuri_api.media.domain.MediaAssetStatus
import org.springframework.test.util.ReflectionTestUtils
import java.util.*

/** DB가 채우는 id를 단위 테스트에서 직접 넣는다. */
fun <T : Any> T.withId(id: Long): T = also { ReflectionTestUtils.setField(it, "id", id) }

object MediaFixture {

    fun originalImage(
        contentId: Long,
        displayOrder: Int = 0,
        storageKey: String = "media/$contentId/${UUID.randomUUID()}.png",
    ) = MediaAsset.createOriginal(contentId, storageKey, "image/png", 1024L, displayOrder)

    fun driveTo(asset: MediaAsset, status: MediaAssetStatus): MediaAsset = asset.also {
        when (status) {
            MediaAssetStatus.PENDING -> Unit
            MediaAssetStatus.UPLOADING -> it.markUploading()
            MediaAssetStatus.UPLOADED -> it.markUploaded(1024L)
            MediaAssetStatus.PROCESSING -> { it.markUploaded(1024L); it.markProcessing() }
            MediaAssetStatus.READY -> { it.markUploaded(1024L); it.markReady() }
            MediaAssetStatus.FAILED -> it.markFailed()
        }
    }

    fun originalWithStatus(id: Long, status: MediaAssetStatus, contentId: Long = 1L): MediaAsset =
        driveTo(originalImage(contentId, storageKey = "media/$contentId/$id.png").withId(id), status)

    fun derivedWithStatus(id: Long, role: AssetRole, sourceId: Long, status: MediaAssetStatus, contentId: Long = 1L): MediaAsset =
        driveTo(
            MediaAsset.createDerived(contentId, role, sourceId, "media/$contentId/$id.bin", "image/webp").withId(id),
            status,
        )
}