package com.nuri.nuri_api.media.domain

import com.nuri.nuri_api.common.exception.BusinessException
import com.nuri.nuri_api.media.MediaFixture
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class MediaAssetTest : FunSpec({

    fun original(
        contentId: Long = 1L,
        storageKey: String = "media/1/a.png",
        mimeType: String = "image/png",
        size: Long = 1024L,
        displayOrder: Int = 0,
    ) = MediaAsset.createOriginal(contentId, storageKey, mimeType, size, displayOrder)

    fun derived(contentId: Long = 1L, sourceAssetId: Long = 10L) =
        MediaAsset.createDerived(contentId, AssetRole.OPTIMIZED, sourceAssetId, "media/1/b.webp", "image/webp")

    fun assetIn(status: MediaAssetStatus) = MediaFixture.driveTo(original(), status)

    context("원본 생성") {
        test("ORIGINAL 역할의 PENDING 상태로 생성되고 MIME은 소문자로 정규화된다") {
            val asset = original(mimeType = "Image/PNG")

            asset.assetRole shouldBe AssetRole.ORIGINAL
            asset.sourceAssetId shouldBe null
            asset.status shouldBe MediaAssetStatus.PENDING
            asset.mimeType shouldBe "image/png"
            asset.fileSize shouldBe 1024L
        }

        mapOf<String, () -> MediaAsset>(
            "contentId가 0" to { original(contentId = 0) },
            "contentId가 음수" to { original(contentId = -1) },
            "storageKey가 비어 있음" to { original(storageKey = " ") },
            "mimeType이 비어 있음" to { original(mimeType = "") },
            "fileSize가 0" to { original(size = 0) },
            "displayOrder가 음수" to { original(displayOrder = -1) },
        ).forEach { (name, create) ->
            test("$name 이면 INVALID_MEDIA_ASSET 예외가 발생한다") {
                shouldThrow<BusinessException> { create() }.errorCode shouldBe MediaErrorCode.INVALID_MEDIA_ASSET
            }
        }
    }

    context("가공 파일 생성") {
        test("원본을 가리키고 파일 크기는 비어 있는 PENDING 상태로 생성된다") {
            val derived = MediaAsset.createDerived(1L, AssetRole.OPTIMIZED, 10L, "media/1/b.webp", "image/webp")

            derived.assetRole shouldBe AssetRole.OPTIMIZED
            derived.sourceAssetId shouldBe 10L
            derived.fileSize shouldBe null
            derived.status shouldBe MediaAssetStatus.PENDING
        }

        test("ORIGINAL 역할은 가공 파일로 만들 수 없다") {
            shouldThrow<BusinessException> {
                MediaAsset.createDerived(1L, AssetRole.ORIGINAL, 10L, "media/1/b.webp", "image/webp")
            }.errorCode shouldBe MediaErrorCode.INVALID_MEDIA_ASSET
        }

        listOf(0L, -1L).forEach { sourceAssetId ->
            test("sourceAssetId가 $sourceAssetId 이면 INVALID_MEDIA_ASSET 예외가 발생한다") {
                shouldThrow<BusinessException> { derived(sourceAssetId = sourceAssetId) }
                    .errorCode shouldBe MediaErrorCode.INVALID_MEDIA_ASSET
            }
        }

        test("가공 파일의 contentId가 0 이하면 INVALID_MEDIA_ASSET 예외가 발생한다") {
            shouldThrow<BusinessException> { derived(contentId = 0) }
                .errorCode shouldBe MediaErrorCode.INVALID_MEDIA_ASSET
        }
    }

    context("상태 전이") {
        val actions = mapOf<MediaAssetStatus, (MediaAsset) -> Unit>(
            MediaAssetStatus.UPLOADING to { it.markUploading() },
            MediaAssetStatus.UPLOADED to { it.markUploaded(4096L) },
            MediaAssetStatus.PROCESSING to { it.markProcessing() },
            MediaAssetStatus.READY to { it.markReady() },
            MediaAssetStatus.FAILED to { it.markFailed() },
        )

        MediaAssetStatus.entries.forEach { from ->
            actions.forEach { (to, action) ->
                val allowed = from.canTransitionTo(to)
                test("$from 에서 $to 로 변경: ${if (allowed) "성공" else "INVALID_MEDIA_STATUS_TRANSITION"}") {
                    val asset = assetIn(from)

                    if (allowed) {
                        shouldNotThrowAny { action(asset) }
                        asset.status shouldBe to
                    } else {
                        shouldThrow<BusinessException> { action(asset) }
                            .errorCode shouldBe MediaErrorCode.INVALID_MEDIA_STATUS_TRANSITION
                        asset.status shouldBe from
                    }
                }
            }
        }
    }

    context("업로드 완료") {
        test("markUploaded는 파일 크기를 실제 크기로 덮어쓴다") {
            original(size = 1024L).also { it.markUploaded(5000L) }.fileSize shouldBe 5000L
        }

        test("잘못된 크기면 예외가 발생하고 상태와 크기는 그대로다") {
            val asset = original()

            shouldThrow<BusinessException> { asset.markUploaded(0) }
                .errorCode shouldBe MediaErrorCode.INVALID_MEDIA_ASSET

            asset.status shouldBe MediaAssetStatus.PENDING
            asset.fileSize shouldBe 1024L
        }
    }
})