package com.nuri.nuri_api.media.application

import com.nuri.nuri_api.common.exception.BusinessException
import com.nuri.nuri_api.content.domain.ContentType
import com.nuri.nuri_api.media.application.dto.ValidatedUpload
import com.nuri.nuri_api.media.domain.MediaErrorCode
import com.nuri.nuri_api.media.infrastructure.MediaProperties
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class MediaUploadPolicyTest : FunSpec({

    val policy = MediaUploadPolicy(MediaProperties())
    val mib = 1024L * 1024L

    test("허용된 MIME은 정규화되고 확장자가 정해진다") {
        policy.validate(ContentType.IMAGE, " Image/JPEG ", mib) shouldBe ValidatedUpload("image/jpeg", "jpg")
        policy.validate(ContentType.IMAGE, "image/png", mib) shouldBe ValidatedUpload("image/png", "png")
        policy.validate(ContentType.IMAGE, "image/webp", mib) shouldBe ValidatedUpload("image/webp", "webp")
        policy.validate(ContentType.VIDEO, "video/mp4", mib) shouldBe ValidatedUpload("video/mp4", "mp4")
    }

    listOf(
        ContentType.IMAGE to "video/mp4",
        ContentType.VIDEO to "image/png",
        ContentType.IMAGE to "image/gif",
        ContentType.IMAGE to "application/pdf",
    ).forEach { (type, mime) ->
        test("$type 콘텐츠에 $mime 는 INVALID_MEDIA_TYPE 이다") {
            shouldThrow<BusinessException> { policy.validate(type, mime, mib) }
                .errorCode shouldBe MediaErrorCode.INVALID_MEDIA_TYPE
        }
    }

    test("크기 상한 정각은 허용되고 1바이트라도 넘으면 MEDIA_SIZE_EXCEEDED 이다") {
        policy.validate(ContentType.IMAGE, "image/png", 20 * mib)
        policy.validate(ContentType.VIDEO, "video/mp4", 50 * mib)

        shouldThrow<BusinessException> { policy.validate(ContentType.IMAGE, "image/png", 20 * mib + 1) }
            .errorCode shouldBe MediaErrorCode.MEDIA_SIZE_EXCEEDED
        shouldThrow<BusinessException> { policy.validate(ContentType.VIDEO, "video/mp4", 50 * mib + 1) }
            .errorCode shouldBe MediaErrorCode.MEDIA_SIZE_EXCEEDED
    }

    test("0 이하의 크기는 INVALID_MEDIA_ASSET 이다") {
        shouldThrow<BusinessException> { policy.validate(ContentType.IMAGE, "image/png", 0) }
            .errorCode shouldBe MediaErrorCode.INVALID_MEDIA_ASSET
    }

    test("개수 상한은 이미지 10개, 영상 1개이고 영상은 설정으로 바뀌지 않는다") {
        policy.maxOriginalAssetCount(ContentType.IMAGE) shouldBe 10
        policy.maxOriginalAssetCount(ContentType.VIDEO) shouldBe 1
        MediaUploadPolicy(MediaProperties(maxImagesPerContent = 3)).maxOriginalAssetCount(ContentType.VIDEO) shouldBe 1
    }
})