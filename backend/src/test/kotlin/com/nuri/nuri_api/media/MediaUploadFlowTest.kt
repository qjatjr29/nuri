package com.nuri.nuri_api.media

import com.nuri.nuri_api.channel.ChannelFixture
import com.nuri.nuri_api.channel.domain.ChannelRepository
import com.nuri.nuri_api.common.exception.BusinessException
import com.nuri.nuri_api.content.ContentFixture
import com.nuri.nuri_api.content.domain.ContentRepository
import com.nuri.nuri_api.content.domain.ContentType
import com.nuri.nuri_api.media.application.MediaService
import com.nuri.nuri_api.media.application.command.InitiateUploadCommand
import com.nuri.nuri_api.media.domain.*
import com.nuri.nuri_api.media.infrastructure.MediaProperties
import com.nuri.nuri_api.support.PostgresContainerConfig
import com.nuri.nuri_api.user.UserFixture
import com.nuri.nuri_api.user.domain.UserRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.extensions.ApplyExtension
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.shouldBe
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import java.time.Instant
import java.time.temporal.ChronoUnit

@ApplyExtension(SpringExtension::class)
@SpringBootTest(properties = ["nuri.storage.type=memory"])
@Import(PostgresContainerConfig::class)
class MediaUploadFlowTest(
    private val mediaService: MediaService,
    private val properties: MediaProperties,
    private val userRepository: UserRepository,
    private val channelRepository: ChannelRepository,
    private val contentRepository: ContentRepository,
    private val mediaAssetRepository: MediaAssetRepository,
    private val uploadSessionRepository: UploadSessionRepository,
) : FunSpec({

    // 트랜잭션 롤백을 쓰지 않으므로 직접 정리한다 (FK 순서 주의)
    afterEach {
        uploadSessionRepository.deleteAll()
        mediaAssetRepository.deleteAll()
        contentRepository.deleteAll()
        channelRepository.deleteAll()
        userRepository.deleteAll()
    }

    data class Setup(val creatorId: Long, val channelId: Long, val contentId: Long)

    fun setup(type: ContentType = ContentType.IMAGE): Setup {
        val creatorId = userRepository.saveAndFlush(UserFixture.create()).id!!
        val channelId = channelRepository.saveAndFlush(ChannelFixture.create(creatorId)).id!!
        val contentId = contentRepository.saveAndFlush(ContentFixture.create(channelId, contentType = type)).id!!
        return Setup(creatorId, channelId, contentId)
    }

    test("업로드 세션을 만들면 에셋(PENDING)과 세션(INITIATED)이 저장된다") {
        val (creatorId, _, contentId) = setup()

        val before = Instant.now()
        val result = mediaService.initiateUpload(creatorId, InitiateUploadCommand(contentId, "image/png", 2048))
        val after = Instant.now()

        val asset = mediaAssetRepository.findById(result.mediaAssetId).get()
        val session = uploadSessionRepository.findById(result.uploadSessionId).get()
        asset.status shouldBe MediaAssetStatus.PENDING
        asset.assetRole shouldBe AssetRole.ORIGINAL
        asset.contentId shouldBe contentId
        asset.displayOrder shouldBe 0
        session.status shouldBe UploadSessionStatus.INITIATED
        session.mediaAssetId shouldBe asset.id

        // PostgreSQL은 마이크로초까지만 저장하므로 비교 전에 정밀도를 맞춘다
        session.expiresAt shouldBe result.sessionExpiresAt.truncatedTo(ChronoUnit.MICROS)

        // 시스템 시계를 쓰므로 정확한 값 대신 호출 전후 범위로 검증한다
        val sessionTtl = properties.uploadSessionTtl
        val urlTtl = properties.presignedUrlTtl
        (result.sessionExpiresAt in before.plus(sessionTtl)..after.plus(sessionTtl)) shouldBe true
        (result.upload.expiresAt in before.plus(urlTtl)..after.plus(urlTtl)) shouldBe true
        (result.sessionExpiresAt > result.upload.expiresAt) shouldBe true // 세션이 URL보다 길게 유효하다(완료 유예)
    }

    test("진행 중인 에셋은 개수 계산에서 제외되어 영상 세션을 여러 번 만들 수 있다") {
        val (creatorId, _, contentId) = setup(ContentType.VIDEO)

        repeat(3) {
            mediaService.initiateUpload(creatorId, InitiateUploadCommand(contentId, "video/mp4", 4096))
        }

        mediaAssetRepository.findAllByContentIdOrderByDisplayOrderAscIdAsc(contentId).map { it.displayOrder } shouldBe
                listOf(0, 1, 2)
    }

    test("확정된 에셋이 상한에 도달하면 더 만들 수 없다") {
        val (creatorId, _, contentId) = setup(ContentType.VIDEO)
        val first = mediaService.initiateUpload(creatorId, InitiateUploadCommand(contentId, "video/mp4", 4096))
        // 완료 처리는 MEDIA-03에서 구현하므로 여기서는 에셋 상태를 직접 확정시킨다
        mediaAssetRepository.findById(first.mediaAssetId).get().also {
            it.markUploaded(4096)
            mediaAssetRepository.saveAndFlush(it)
        }

        shouldThrow<BusinessException> {
            mediaService.initiateUpload(creatorId, InitiateUploadCommand(contentId, "video/mp4", 4096))
        }.errorCode shouldBe MediaErrorCode.MEDIA_COUNT_EXCEEDED
        mediaAssetRepository.findAllByContentIdOrderByDisplayOrderAscIdAsc(contentId).size shouldBe 1
    }

    test("소유자가 아닌 사용자의 요청은 거절되고 아무것도 저장되지 않는다") {
        val (_, _, contentId) = setup()
        val strangerId = userRepository.saveAndFlush(UserFixture.create(email = "stranger@example.com")).id!!

        shouldThrow<BusinessException> {
            mediaService.initiateUpload(strangerId, InitiateUploadCommand(contentId, "image/png", 2048))
        }
        mediaAssetRepository.findAllByContentIdOrderByDisplayOrderAscIdAsc(contentId).size shouldBe 0
    }
})