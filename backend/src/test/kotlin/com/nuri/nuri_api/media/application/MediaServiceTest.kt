package com.nuri.nuri_api.media.application

import com.nuri.nuri_api.common.exception.BusinessException
import com.nuri.nuri_api.common.exception.ErrorCode
import com.nuri.nuri_api.content.application.ContentService
import com.nuri.nuri_api.content.application.result.ContentInfo
import com.nuri.nuri_api.content.domain.ContentErrorCode
import com.nuri.nuri_api.content.domain.ContentStatus
import com.nuri.nuri_api.content.domain.ContentType
import com.nuri.nuri_api.media.application.command.InitiateUploadCommand
import com.nuri.nuri_api.media.application.port.MediaStoragePort
import com.nuri.nuri_api.media.application.port.PresignedUpload
import com.nuri.nuri_api.media.application.port.UploadUrlRequest
import com.nuri.nuri_api.media.domain.*
import com.nuri.nuri_api.media.infrastructure.MediaProperties
import com.nuri.nuri_api.media.withId
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldEndWith
import io.kotest.matchers.string.shouldStartWith
import io.mockk.*
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class MediaServiceTest : FunSpec({

    val now = Instant.parse("2026-12-20T00:00:00Z")
    val owner = 100L
    val stranger = 999L
    val mib = 1024L * 1024L

    val mediaAssetRepository = mockk<MediaAssetRepository>()
    val uploadSessionRepository = mockk<UploadSessionRepository>()
    val contentService = mockk<ContentService>()
    val storage = mockk<MediaStoragePort>()
    val properties = MediaProperties()
    val service = MediaService(
        contentService, mediaAssetRepository, uploadSessionRepository,
        MediaUploadPolicy(properties),  storage, properties, Clock.fixed(now, ZoneOffset.UTC),
    )

    beforeEach { clearMocks(mediaAssetRepository, uploadSessionRepository, contentService, storage) }

    fun contentInfo(type: ContentType = ContentType.IMAGE, status: ContentStatus = ContentStatus.DRAFT) =
        ContentInfo(10L, 1L, "제목", null, type, status, null)

    fun givenContent(type: ContentType = ContentType.IMAGE, status: ContentStatus = ContentStatus.DRAFT) =
        every { contentService.getContentForOwner(owner, 10L) } returns contentInfo(type, status)

    fun givenConfirmedCount(count: Long) = every {
        mediaAssetRepository.countByContentIdAndAssetRoleAndStatusIn(10L, AssetRole.ORIGINAL, MediaAssetStatus.CONFIRMED)
    } returns count

    fun givenNextOrderSource(max: Int?) =
        every { mediaAssetRepository.findMaxDisplayOrder(10L, AssetRole.ORIGINAL) } returns max

    fun givenSaves(assetId: Long = 20L, sessionId: Long = 30L, savedAsset: io.mockk.CapturingSlot<MediaAsset>, savedSession: io.mockk.CapturingSlot<UploadSession>) {
        every { mediaAssetRepository.save(capture(savedAsset)) } answers { savedAsset.captured.withId(assetId) }
        every { uploadSessionRepository.save(capture(savedSession)) } answers { savedSession.captured.withId(sessionId) }
    }

    fun presigned() =
        PresignedUpload("https://upload", "PUT", mapOf("Content-Type" to "image/png"), now.plusSeconds(900))

    fun initiate(mime: String = "image/png", size: Long = 2 * mib) =
        service.initiateUpload(owner, InitiateUploadCommand(10L, mime, size))

    fun errorOf(block: () -> Unit): ErrorCode = shouldThrow<BusinessException> { block() }.errorCode

    fun verifyNothingSaved() {
        verify(exactly = 0) { mediaAssetRepository.save(any<MediaAsset>()) }
        verify(exactly = 0) { uploadSessionRepository.save(any<UploadSession>()) }
        verify(exactly = 0) { storage.createUploadUrl(any()) }
    }

    context("정상 생성") {
        test("이미지: 에셋(PENDING)과 세션(INITIATED)을 저장하고 정책 시간대로 URL을 발급한다") {
            givenContent(); givenConfirmedCount(0); givenNextOrderSource(2)
            val savedAsset = slot<MediaAsset>(); val savedSession = slot<UploadSession>(); val urlRequest = slot<UploadUrlRequest>()
            givenSaves(savedAsset = savedAsset, savedSession = savedSession)
            every { storage.createUploadUrl(capture(urlRequest)) } returns presigned()

            val result = initiate()

            result.uploadSessionId shouldBe 30L
            result.mediaAssetId shouldBe 20L
            result.upload.url shouldBe "https://upload"
            result.sessionExpiresAt shouldBe now.plus(Duration.ofMinutes(20))

            savedAsset.captured.storageKey shouldStartWith "media/10/"
            savedAsset.captured.storageKey shouldEndWith ".png"
            savedAsset.captured.status shouldBe MediaAssetStatus.PENDING
            savedAsset.captured.assetRole shouldBe AssetRole.ORIGINAL
            savedAsset.captured.fileSize shouldBe 2 * mib
            savedAsset.captured.displayOrder shouldBe 3
            savedSession.captured.status shouldBe UploadSessionStatus.INITIATED
            savedSession.captured.mediaAssetId shouldBe 20L

            urlRequest.captured.storageKey shouldBe savedAsset.captured.storageKey
            urlRequest.captured.contentType shouldBe "image/png"
            urlRequest.captured.contentLength shouldBe 2 * mib
            urlRequest.captured.expiresIn shouldBe Duration.ofMinutes(15)
        }

        test("영상: mp4 확장자로 생성된다") {
            givenContent(ContentType.VIDEO); givenConfirmedCount(0); givenNextOrderSource(null)
            val savedAsset = slot<MediaAsset>(); val savedSession = slot<UploadSession>()
            givenSaves(savedAsset = savedAsset, savedSession = savedSession)
            every { storage.createUploadUrl(any()) } returns presigned()

            initiate(mime = "video/mp4", size = 10 * mib)

            savedAsset.captured.storageKey shouldEndWith ".mp4"
            savedAsset.captured.mimeType shouldBe "video/mp4"
        }

        test("첫 에셋의 표시 순서는 0이다") {
            givenContent(); givenConfirmedCount(0); givenNextOrderSource(null)
            val savedAsset = slot<MediaAsset>(); val savedSession = slot<UploadSession>()
            givenSaves(savedAsset = savedAsset, savedSession = savedSession)
            every { storage.createUploadUrl(any()) } returns presigned()

            initiate()

            savedAsset.captured.displayOrder shouldBe 0
        }

        test("MIME은 정규화되고 클라이언트 입력은 저장 경로에 쓰이지 않는다") {
            givenContent(); givenConfirmedCount(0); givenNextOrderSource(null)
            val savedAsset = slot<MediaAsset>(); val savedSession = slot<UploadSession>()
            givenSaves(savedAsset = savedAsset, savedSession = savedSession)
            every { storage.createUploadUrl(any()) } returns presigned()

            initiate(mime = " Image/JPEG ")

            savedAsset.captured.mimeType shouldBe "image/jpeg"
            savedAsset.captured.storageKey shouldEndWith ".jpg"
        }

        listOf(ContentStatus.DRAFT, ContentStatus.UNPUBLISHED).forEach { status ->
            test("$status 콘텐츠에는 업로드할 수 있다") {
                givenContent(status = status); givenConfirmedCount(0); givenNextOrderSource(null)
                val savedAsset = slot<MediaAsset>(); val savedSession = slot<UploadSession>()
                givenSaves(savedAsset = savedAsset, savedSession = savedSession)
                every { storage.createUploadUrl(any()) } returns presigned()

                initiate().mediaAssetId shouldBe 20L
            }
        }
    }

    context("예외 발생") {
        test("소유자가 아니면 NOT_CONTENT_OWNER 예외가 발생하고 아무것도 저장하지 않는다") {
            every { contentService.getContentForOwner(stranger, 10L) } throws
                    BusinessException(ContentErrorCode.NOT_CONTENT_OWNER)

            errorOf { service.initiateUpload(stranger, InitiateUploadCommand(10L, "image/png", mib)) } shouldBe
                    ContentErrorCode.NOT_CONTENT_OWNER
            verifyNothingSaved()
        }

        test("삭제되었거나 없는 콘텐츠는 CONTENT_NOT_FOUND 예외가 발생한다") {
            every { contentService.getContentForOwner(owner, 10L) } throws
                    BusinessException(ContentErrorCode.CONTENT_NOT_FOUND)

            errorOf { initiate() } shouldBe ContentErrorCode.CONTENT_NOT_FOUND
            verifyNothingSaved()
        }

        test("발행된 콘텐츠에는 업로드할 수 없다") {
            givenContent(status = ContentStatus.PUBLISHED)

            errorOf { initiate() } shouldBe MediaErrorCode.MEDIA_LOCKED_BY_PUBLISHED_CONTENT
            verifyNothingSaved()
        }

        listOf(
            ContentType.IMAGE to "video/mp4",
            ContentType.VIDEO to "image/png",
            ContentType.IMAGE to "image/gif",
        ).forEach { (type, mime) ->
            test("$type 콘텐츠에 $mime 는 INVALID_MEDIA_TYPE 이다") {
                givenContent(type)

                errorOf { initiate(mime = mime) } shouldBe MediaErrorCode.INVALID_MEDIA_TYPE
                verifyNothingSaved()
            }
        }

        test("이미지가 20MiB를 넘으면 MEDIA_SIZE_EXCEEDED 이다") {
            givenContent(ContentType.IMAGE)

            errorOf { initiate(size = 20 * mib + 1) } shouldBe MediaErrorCode.MEDIA_SIZE_EXCEEDED
            verifyNothingSaved()
        }

        test("영상이 50MiB를 넘으면 MEDIA_SIZE_EXCEEDED 이다") {
            givenContent(ContentType.VIDEO)

            errorOf { initiate(mime = "video/mp4", size = 50 * mib + 1) } shouldBe MediaErrorCode.MEDIA_SIZE_EXCEEDED
            verifyNothingSaved()
        }

        test("이미지는 확정 에셋이 10개면 더 만들 수 없고 9개면 만들 수 있다") {
            givenContent(ContentType.IMAGE); givenConfirmedCount(10)
            errorOf { initiate() } shouldBe MediaErrorCode.MEDIA_COUNT_EXCEEDED
            verifyNothingSaved()

            givenConfirmedCount(9); givenNextOrderSource(8)
            val savedAsset = slot<MediaAsset>(); val savedSession = slot<UploadSession>()
            givenSaves(savedAsset = savedAsset, savedSession = savedSession)
            every { storage.createUploadUrl(any()) } returns presigned()

            initiate().mediaAssetId shouldBe 20L
        }

        test("영상은 확정 에셋이 1개면 더 만들 수 없다") {
            givenContent(ContentType.VIDEO); givenConfirmedCount(1)

            errorOf { initiate(mime = "video/mp4") } shouldBe MediaErrorCode.MEDIA_COUNT_EXCEEDED
            verifyNothingSaved()
        }

        test("권한 오류는 형식 검증 오류보다 먼저 판단한다") {
            every { contentService.getContentForOwner(stranger, 10L) } throws
                    BusinessException(ContentErrorCode.NOT_CONTENT_OWNER)

            errorOf { service.initiateUpload(stranger, InitiateUploadCommand(10L, "application/pdf", 0)) } shouldBe
                    ContentErrorCode.NOT_CONTENT_OWNER
        }
    }

    context("Storage 장애") {
        test("URL 발급이 실패하면 MEDIA_STORAGE_ERROR 예외가 발생한다") {
            givenContent(); givenConfirmedCount(0); givenNextOrderSource(null)
            val savedAsset = slot<MediaAsset>(); val savedSession = slot<UploadSession>()
            givenSaves(savedAsset = savedAsset, savedSession = savedSession)
            every { storage.createUploadUrl(any()) } throws MediaStorageException("sign failed")

            // 저장된 에셋·세션의 롤백은 트랜잭션 경계라서 통합 테스트에서 검증한다
            errorOf { initiate() } shouldBe MediaErrorCode.MEDIA_STORAGE_ERROR
        }
    }
})