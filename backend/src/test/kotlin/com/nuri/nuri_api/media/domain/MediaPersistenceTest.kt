package com.nuri.nuri_api.media.domain

import com.nuri.nuri_api.channel.ChannelFixture
import com.nuri.nuri_api.channel.domain.ChannelRepository
import com.nuri.nuri_api.content.ContentFixture
import com.nuri.nuri_api.content.domain.ContentRepository
import com.nuri.nuri_api.media.MediaFixture
import com.nuri.nuri_api.support.JpaIntegrationTest
import com.nuri.nuri_api.user.UserFixture
import com.nuri.nuri_api.user.domain.UserRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.extensions.ApplyExtension
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import jakarta.persistence.EntityManager
import org.springframework.dao.DataIntegrityViolationException
import java.time.Instant

@ApplyExtension(SpringExtension::class)
@JpaIntegrationTest
class MediaPersistenceTest(
    mediaAssetRepository: MediaAssetRepository,
    uploadSessionRepository: UploadSessionRepository,
    contentRepository: ContentRepository,
    channelRepository: ChannelRepository,
    userRepository: UserRepository,
    em: EntityManager,
) : FunSpec({

    fun saveContent(): Long {
        val creatorId = userRepository.saveAndFlush(UserFixture.create()).id!!
        val channelId = channelRepository.saveAndFlush(ChannelFixture.create(creatorId)).id!!
        return contentRepository.saveAndFlush(ContentFixture.create(channelId)).id!!
    }

    test("원본 에셋을 저장하고 다시 읽으면 필드와 enum이 복원된다") {
        val contentId = saveContent()
        val asset = MediaAsset.createOriginal(contentId, "media/$contentId/a.png", "image/png", 1024L, 0)
        asset.markUploaded(2048L)
        val id = mediaAssetRepository.saveAndFlush(asset).id!!
        em.clear()

        val found = mediaAssetRepository.findById(id).get()

        found.assetRole shouldBe AssetRole.ORIGINAL
        found.status shouldBe MediaAssetStatus.UPLOADED
        found.fileSize shouldBe 2048L
        found.sourceAssetId shouldBe null
        found.createdAt.shouldNotBeNull()
    }

    test("가공 에셋은 원본을 가리키고 파일 크기 없이 저장된다") {
        val contentId = saveContent()
        val originalId = mediaAssetRepository.saveAndFlush(MediaFixture.originalImage(contentId)).id!!
        val derived = MediaAsset.createDerived(contentId, AssetRole.OPTIMIZED, originalId, "media/$contentId/o.webp", "image/webp")
        val id = mediaAssetRepository.saveAndFlush(derived).id!!
        em.clear()

        val found = mediaAssetRepository.findById(id).get()

        found.assetRole shouldBe AssetRole.OPTIMIZED
        found.sourceAssetId shouldBe originalId
        found.fileSize shouldBe null
    }

    test("세션을 저장하고 다시 읽으면 상태와 시각이 복원된다") {
        val contentId = saveContent()
        val assetId = mediaAssetRepository.saveAndFlush(MediaFixture.originalImage(contentId)).id!!
        val expiresAt = Instant.parse("2026-12-20T00:20:00Z")
        val sessionId = uploadSessionRepository.saveAndFlush(UploadSession.initiate(assetId, expiresAt)).id!!
        em.clear()

        val found = uploadSessionRepository.findById(sessionId).get()

        found.mediaAssetId shouldBe assetId
        found.status shouldBe UploadSessionStatus.INITIATED
        found.expiresAt shouldBe expiresAt
        found.createdAt.shouldNotBeNull()
    }

    test("같은 storage_key는 UNIQUE 제약으로 거부된다") {
        val contentId = saveContent()
        mediaAssetRepository.saveAndFlush(MediaFixture.originalImage(contentId, storageKey = "media/dup.png"))

        shouldThrow<DataIntegrityViolationException> {
            mediaAssetRepository.saveAndFlush(MediaFixture.originalImage(contentId, storageKey = "media/dup.png"))
        }
    }

    test("존재하지 않는 content_id는 FK 제약으로 거부된다") {
        shouldThrow<DataIntegrityViolationException> {
            mediaAssetRepository.saveAndFlush(MediaFixture.originalImage(contentId = Long.MAX_VALUE))
        }
    }

    test("존재하지 않는 media_asset_id를 가진 세션은 FK 제약으로 거부된다") {
        shouldThrow<DataIntegrityViolationException> {
            uploadSessionRepository.saveAndFlush(
                UploadSession.initiate(Long.MAX_VALUE, Instant.parse("2026-12-20T00:20:00Z"))
            )
        }
    }

    test("표시 순서 최댓값, 확정 에셋 개수, 안정 정렬 조회가 동작한다") {
        val contentId = saveContent()
        val first = mediaAssetRepository.saveAndFlush(MediaFixture.originalImage(contentId, displayOrder = 3))
        val second = mediaAssetRepository.saveAndFlush(MediaFixture.originalImage(contentId, displayOrder = 3))
        val third = mediaAssetRepository.saveAndFlush(MediaFixture.originalImage(contentId, displayOrder = 0))
        first.markUploaded(10L)
        second.markUploaded(10L)
        second.markReady()
        mediaAssetRepository.flush()
        em.clear()

        mediaAssetRepository.findMaxDisplayOrder(contentId, AssetRole.ORIGINAL) shouldBe 3
        mediaAssetRepository.findMaxDisplayOrder(Long.MAX_VALUE, AssetRole.ORIGINAL) shouldBe null
        // 확정 에셋은 UPLOADED, READY 두 개 (PENDING인 third는 제외)
        mediaAssetRepository.countByContentIdAndAssetRoleAndStatusIn(
            contentId, AssetRole.ORIGINAL, MediaAssetStatus.CONFIRMED,
        ) shouldBe 2
        // 표시 순서가 같으면 id 순
        mediaAssetRepository.findAllByContentIdOrderByDisplayOrderAscIdAsc(contentId).map { it.id } shouldBe
                listOf(third.id, first.id, second.id)
    }

    test("행 잠금 조회로 세션을 읽을 수 있다") {
        val contentId = saveContent()
        val assetId = mediaAssetRepository.saveAndFlush(MediaFixture.originalImage(contentId)).id!!
        val sessionId = uploadSessionRepository.saveAndFlush(
            UploadSession.initiate(assetId, Instant.parse("2026-12-20T00:20:00Z"))
        ).id!!
        em.clear()

        uploadSessionRepository.findByIdForUpdate(sessionId)?.id shouldBe sessionId
    }
})