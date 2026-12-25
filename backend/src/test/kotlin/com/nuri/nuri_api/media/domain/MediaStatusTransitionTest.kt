package com.nuri.nuri_api.media.domain

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class MediaStatusTransitionTest : FunSpec({

    val assetAllowed = mapOf(
        MediaAssetStatus.PENDING to setOf(MediaAssetStatus.UPLOADING, MediaAssetStatus.UPLOADED,
            MediaAssetStatus.FAILED
        ),
        MediaAssetStatus.UPLOADING to setOf(MediaAssetStatus.UPLOADED, MediaAssetStatus.FAILED),
        MediaAssetStatus.UPLOADED to setOf(MediaAssetStatus.PROCESSING, MediaAssetStatus.READY, MediaAssetStatus.FAILED),
        MediaAssetStatus.PROCESSING to setOf(MediaAssetStatus.READY, MediaAssetStatus.FAILED),
        MediaAssetStatus.READY to emptySet(),
        MediaAssetStatus.FAILED to emptySet(),
    )

    MediaAssetStatus.entries.forEach { from ->
        MediaAssetStatus.entries.forEach { to ->
            val expected = to in assetAllowed.getValue(from)
            test("MediaAsset $from -> $to 는 ${if (expected) "허용" else "거부"}된다") {
                from.canTransitionTo(to) shouldBe expected
            }
        }
    }

    test("확정 상태는 UPLOADED, PROCESSING, READY 이다") {
        MediaAssetStatus.CONFIRMED shouldBe setOf(
            MediaAssetStatus.UPLOADED,
            MediaAssetStatus.PROCESSING,
            MediaAssetStatus.READY,
        )
    }

    val sessionAllowed = mapOf(
        UploadSessionStatus.INITIATED to setOf(
            UploadSessionStatus.IN_PROGRESS, UploadSessionStatus.COMPLETED,
            UploadSessionStatus.ABORTED, UploadSessionStatus.EXPIRED, UploadSessionStatus.FAILED,
        ),
        UploadSessionStatus.IN_PROGRESS to setOf(
            UploadSessionStatus.COMPLETED, UploadSessionStatus.ABORTED,
            UploadSessionStatus.EXPIRED, UploadSessionStatus.FAILED,
        ),
        UploadSessionStatus.COMPLETED to emptySet(),
        UploadSessionStatus.ABORTED to emptySet(),
        UploadSessionStatus.EXPIRED to emptySet(),
        UploadSessionStatus.FAILED to emptySet(),
    )

    UploadSessionStatus.entries.forEach { from ->
        UploadSessionStatus.entries.forEach { to ->
            val expected = to in sessionAllowed.getValue(from)
            test("UploadSession $from -> $to 는 ${if (expected) "허용" else "거부"}된다") {
                from.canTransitionTo(to) shouldBe expected
            }
        }
    }

    test("진행 중인 세션 상태는 INITIATED, IN_PROGRESS 뿐이다") {
        UploadSessionStatus.entries.filter { it.isActive } shouldBe
                listOf(UploadSessionStatus.INITIATED, UploadSessionStatus.IN_PROGRESS)
    }

    test("진행 중 업로드와 실패 상태는 확정 상태가 아니다") {
        setOf(MediaAssetStatus.PENDING, MediaAssetStatus.UPLOADING, MediaAssetStatus.FAILED).forEach { MediaAssetStatus.CONFIRMED.contains(it) shouldBe false }
    }
})