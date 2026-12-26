package com.nuri.nuri_api.content.application

import com.nuri.nuri_api.channel.application.ChannelService
import com.nuri.nuri_api.channel.application.result.ChannelInfo
import com.nuri.nuri_api.channel.domain.ChannelErrorCode
import com.nuri.nuri_api.common.exception.BusinessException
import com.nuri.nuri_api.content.ContentFixture
import com.nuri.nuri_api.content.application.command.CreateContentCommand
import com.nuri.nuri_api.content.application.command.UpdateContentCommand
import com.nuri.nuri_api.content.application.port.MediaReadinessChecker
import com.nuri.nuri_api.content.domain.*
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.*
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.SliceImpl
import org.springframework.test.util.ReflectionTestUtils
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class ContentServiceTest : FunSpec({

    val owner = 100L
    val stranger = 999L
    val now = Instant.parse("2026-12-20T00:00:00Z")

    val contentRepository = mockk<ContentRepository>()
    val channelService = mockk<ChannelService>()
    val mediaReadinessChecker = mockk<MediaReadinessChecker>()
    val service = ContentService(
        contentRepository, channelService, mediaReadinessChecker, Clock.fixed(now, ZoneOffset.UTC),
    )

    beforeEach { clearMocks(contentRepository, channelService, mediaReadinessChecker) }

    fun channelInfo() = ChannelInfo(
        id = 1L, creatorId = owner, name = "채널", slug = "my-channel", description = null, bannerImageUrl = null,
    )

    fun content(id: Long = 10L): Content =
        ContentFixture.create(channelId = 1L).also { ReflectionTestUtils.setField(it, "id", id) }

    fun givenChannel() = every { channelService.getChannel(1L) } returns channelInfo()

    fun givenContent(content: Content) =
        every { contentRepository.findByIdAndStatusNot(10L, ContentStatus.DELETED) } returns content

    context("생성") {
        test("채널 소유자는 DRAFT 콘텐츠를 생성할 수 있다") {
            val saved = slot<Content>()
            givenChannel()
            every { contentRepository.save(capture(saved)) } answers {
                saved.captured.also { ReflectionTestUtils.setField(it, "id", 10L) }
            }

            val info = service.createContent(owner, CreateContentCommand(1L, "제목", "설명", ContentType.VIDEO))

            info.id shouldBe 10L
            info.status shouldBe ContentStatus.DRAFT
            info.contentType shouldBe ContentType.VIDEO
        }

        test("채널 소유자가 아니면 NOT_CONTENT_OWNER 예외가 발생한다") {
            givenChannel()

            shouldThrow<BusinessException> {
                service.createContent(stranger, CreateContentCommand(1L, "제목", null, ContentType.IMAGE))
            }.errorCode shouldBe ContentErrorCode.NOT_CONTENT_OWNER
        }

        test("존재하지 않는 채널이면 CHANNEL_NOT_FOUND 예외가 발생한다") {
            every { channelService.getChannel(1L) } throws BusinessException(ChannelErrorCode.CHANNEL_NOT_FOUND)

            shouldThrow<BusinessException> {
                service.createContent(owner, CreateContentCommand(1L, "제목", null, ContentType.IMAGE))
            }.errorCode shouldBe ChannelErrorCode.CHANNEL_NOT_FOUND
        }
    }

    context("수정") {
        test("소유자는 제목과 설명을 교체할 수 있다") {
            givenContent(content())
            givenChannel()

            val info = service.updateContent(owner, 10L, UpdateContentCommand("새 제목", null))

            info.title shouldBe "새 제목"
            info.description shouldBe null
        }

        test("삭제되었거나 없는 콘텐츠는 CONTENT_NOT_FOUND 예외가 발생한다") {
            every { contentRepository.findByIdAndStatusNot(10L, ContentStatus.DELETED) } returns null

            shouldThrow<BusinessException> { service.updateContent(owner, 10L, UpdateContentCommand("제목", null)) }
                .errorCode shouldBe ContentErrorCode.CONTENT_NOT_FOUND
        }

        test("소유자가 아니면 NOT_CONTENT_OWNER 예외가 발생한다") {
            givenContent(content())
            givenChannel()

            shouldThrow<BusinessException> { service.updateContent(stranger, 10L, UpdateContentCommand("제목", null)) }
                .errorCode shouldBe ContentErrorCode.NOT_CONTENT_OWNER
        }
    }

    context("발행") {
        test("미디어가 준비되면 현재 시각으로 발행된다") {
            val target = content()
            givenContent(target)
            givenChannel()
            every { mediaReadinessChecker.isReady(10L, ContentType.IMAGE) } returns true

            val info = service.publishContent(owner, 10L)

            info.status shouldBe ContentStatus.PUBLISHED
            info.publishedAt shouldBe now
        }

        test("미디어가 준비되지 않으면 CONTENT_MEDIA_NOT_READY 예외가 발생하고 상태는 유지된다") {
            val target = content()
            givenContent(target)
            givenChannel()
            every { mediaReadinessChecker.isReady(10L, ContentType.IMAGE) } returns false

            shouldThrow<BusinessException> { service.publishContent(owner, 10L) }
                .errorCode shouldBe ContentErrorCode.CONTENT_MEDIA_NOT_READY
            target.status shouldBe ContentStatus.DRAFT
        }

        test("이미 발행된 콘텐츠를 다시 발행하면 INVALID_STATUS_TRANSITION 예외가 발생한다") {
            val target = content().also { it.publish(now) }
            givenContent(target)
            givenChannel()
            every { mediaReadinessChecker.isReady(any(), any()) } returns true

            shouldThrow<BusinessException> { service.publishContent(owner, 10L) }
                .errorCode shouldBe ContentErrorCode.INVALID_STATUS_TRANSITION
        }

        test("이미 발행된 콘텐츠는 미디어가 준비되지 않아도 상태 전이 오류가 먼저 발생한다") {
            givenContent(content().also { it.publish(now) })
            givenChannel()
            every { mediaReadinessChecker.isReady(any(), any()) } returns false

            shouldThrow<BusinessException> { service.publishContent(owner, 10L) }
                .errorCode shouldBe ContentErrorCode.INVALID_STATUS_TRANSITION
            verify(exactly = 0) { mediaReadinessChecker.isReady(any(), any()) }
        }

        test("소유자가 아니면 NOT_CONTENT_OWNER 예외가 발생한다") {
            givenContent(content())
            givenChannel()

            shouldThrow<BusinessException> { service.publishContent(stranger, 10L) }
                .errorCode shouldBe ContentErrorCode.NOT_CONTENT_OWNER
        }
    }

    context("발행 취소와 삭제") {
        test("발행된 콘텐츠를 발행 취소하면 UNPUBLISHED가 되고 발행 시각은 유지된다") {
            givenContent(content().also { it.publish(now) })
            givenChannel()

            val info = service.unpublishContent(owner, 10L)

            info.status shouldBe ContentStatus.UNPUBLISHED
            info.publishedAt shouldBe now
        }

        test("DRAFT 콘텐츠는 발행 취소할 수 없다") {
            givenContent(content())
            givenChannel()

            shouldThrow<BusinessException> { service.unpublishContent(owner, 10L) }
                .errorCode shouldBe ContentErrorCode.INVALID_STATUS_TRANSITION
        }

        test("삭제하면 DELETED 상태가 된다") {
            val target = content()
            givenContent(target)
            givenChannel()

            service.deleteContent(owner, 10L)

            target.status shouldBe ContentStatus.DELETED
        }

        test("재발행할 때도 미디어 준비 여부를 다시 확인한다") {
            val target = content().also { it.publish(now.minusSeconds(3600)); it.unpublish() }
            givenContent(target)
            givenChannel()
            every { mediaReadinessChecker.isReady(10L, ContentType.IMAGE) } returns false

            shouldThrow<BusinessException> { service.publishContent(owner, 10L) }
                .errorCode shouldBe ContentErrorCode.CONTENT_MEDIA_NOT_READY
            target.status shouldBe ContentStatus.UNPUBLISHED
        }

        test("재발행하면 발행 시각이 현재 시각으로 갱신된다") {
            val target = content().also { it.publish(now.minusSeconds(3600)); it.unpublish() }
            givenContent(target)
            givenChannel()
            every { mediaReadinessChecker.isReady(10L, ContentType.IMAGE) } returns true

            service.publishContent(owner, 10L).publishedAt shouldBe now
        }

        test("이미 삭제된 콘텐츠를 다시 삭제하면 CONTENT_NOT_FOUND 예외가 발생한다") {
            every { contentRepository.findByIdAndStatusNot(10L, ContentStatus.DELETED) } returns null

            shouldThrow<BusinessException> { service.deleteContent(owner, 10L) }
                .errorCode shouldBe ContentErrorCode.CONTENT_NOT_FOUND
        }
    }

    context("소유권") {
        val writeOperations = mapOf<String, () -> Unit>(
            "수정" to { service.updateContent(stranger, 10L, UpdateContentCommand("제목", null)) },
            "발행" to { service.publishContent(stranger, 10L) },
            "발행 취소" to { service.unpublishContent(stranger, 10L) },
            "삭제" to { service.deleteContent(stranger, 10L) },
        )

        writeOperations.forEach { (name, operation) ->
            test("채널 소유자가 아니면 $name 할 수 없고 상태도 바뀌지 않는다") {
                val target = content().also { it.publish(now) }
                givenContent(target)
                givenChannel()

                shouldThrow<BusinessException> { operation() }.errorCode shouldBe ContentErrorCode.NOT_CONTENT_OWNER
                target.status shouldBe ContentStatus.PUBLISHED
            }
        }
    }

    context("공개 조회") {
        test("PUBLISHED 콘텐츠만 조회된다") {
            every { contentRepository.findByIdAndStatus(10L, ContentStatus.PUBLISHED) } returns
                    content().also { it.publish(now) }

            service.getPublishedContent(10L).publishedAt shouldBe now
        }

        test("PUBLISHED가 아니면 CONTENT_NOT_FOUND 예외가 발생한다") {
            every { contentRepository.findByIdAndStatus(10L, ContentStatus.PUBLISHED) } returns null

            shouldThrow<BusinessException> { service.getPublishedContent(10L) }
                .errorCode shouldBe ContentErrorCode.CONTENT_NOT_FOUND
        }

        test("채널별 목록은 다음 페이지 여부를 함께 반환한다") {
            givenChannel()
            every {
                contentRepository.findByChannelIdAndStatusOrderByPublishedAtDescIdDesc(
                    1L, ContentStatus.PUBLISHED, PageRequest.of(0, 20),
                )
            } returns SliceImpl(listOf(content(1L), content(2L)), PageRequest.of(0, 20), true)

            val result = service.getPublishedContentsByChannel(1L, 0, 20)

            result.items.map { it.id } shouldBe listOf(1L, 2L)
            result.hasNext shouldBe true
        }

        test("존재하지 않는 채널의 목록 조회는 CHANNEL_NOT_FOUND 예외가 발생한다") {
            every { channelService.getChannel(1L) } throws BusinessException(ChannelErrorCode.CHANNEL_NOT_FOUND)

            shouldThrow<BusinessException> { service.getPublishedContentsByChannel(1L, 0, 20) }
                .errorCode shouldBe ChannelErrorCode.CHANNEL_NOT_FOUND
        }

        test("페이지 크기는 1~50으로 보정된다") {
            givenChannel()
            val pageable = slot<org.springframework.data.domain.Pageable>()
            every {
                contentRepository.findByChannelIdAndStatusOrderByPublishedAtDescIdDesc(1L, any(), capture(pageable))
            } returns SliceImpl(emptyList(), PageRequest.of(0, 50), false)

            service.getPublishedContentsByChannel(1L, -3, 1000)

            pageable.captured.pageSize shouldBe 50
            pageable.captured.pageNumber shouldBe 0
        }
    }

    context("소유자 조회") {
        test("소유자는 상태와 관계없이 DRAFT 콘텐츠를 조회할 수 있다") {
            givenContent(content())
            givenChannel()

            service.getContentForOwner(owner, 10L).status shouldBe ContentStatus.DRAFT
        }

        test("소유자가 아니면 NOT_CONTENT_OWNER 예외가 발생한다") {
            givenContent(content())
            givenChannel()

            shouldThrow<BusinessException> { service.getContentForOwner(stranger, 10L) }
                .errorCode shouldBe ContentErrorCode.NOT_CONTENT_OWNER
        }

        test("삭제되었거나 없는 콘텐츠는 CONTENT_NOT_FOUND 예외가 발생한다") {
            every { contentRepository.findByIdAndStatusNot(10L, ContentStatus.DELETED) } returns null

            shouldThrow<BusinessException> { service.getContentForOwner(owner, 10L) }
                .errorCode shouldBe ContentErrorCode.CONTENT_NOT_FOUND
        }
    }
})