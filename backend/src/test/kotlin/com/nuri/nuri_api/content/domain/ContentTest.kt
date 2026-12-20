package com.nuri.nuri_api.content.domain

import com.nuri.nuri_api.common.exception.BusinessException
import com.nuri.nuri_api.content.ContentFixture
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant

class ContentTest : FunSpec({

    val t1 = Instant.parse("2026-12-01T00:00:00Z")
    val t2 = Instant.parse("2026-12-20T00:00:00Z")

    fun contentIn(status: ContentStatus): Content = ContentFixture.create(channelId = 1L).also {
        when (status) {
            ContentStatus.DRAFT -> Unit
            ContentStatus.PUBLISHED -> it.publish(t1)
            ContentStatus.UNPUBLISHED -> { it.publish(t1); it.unpublish() }
            ContentStatus.DELETED -> it.delete()
        }
    }

    context("생성") {
        test("DRAFT 상태로 생성되고 발행 시각은 비어 있다") {
            val content = Content.create(1L, "  제목  ", "설명", ContentType.VIDEO)

            content.status shouldBe ContentStatus.DRAFT
            content.title shouldBe "제목"
            content.contentType shouldBe ContentType.VIDEO
            content.publishedAt shouldBe null
        }

        listOf("", "   ", "a".repeat(201)).forEach { title ->
            test("잘못된 제목('${title.take(10)}', ${title.length}자)은 INVALID_CONTENT_TITLE 예외가 발생한다") {
                shouldThrow<BusinessException> { ContentFixture.create(1L, title = title) }
                    .errorCode shouldBe ContentErrorCode.INVALID_CONTENT_TITLE
            }
        }

        test("제목 200자는 허용된다") {
            ContentFixture.create(1L, title = "a".repeat(200)).title.length shouldBe 200
        }
    }

    context("상태 전이") {
        val actions = mapOf<ContentStatus, (Content) -> Unit>(
            ContentStatus.PUBLISHED to { it.publish(t2) },
            ContentStatus.UNPUBLISHED to { it.unpublish() },
            ContentStatus.DELETED to { it.delete() },
        )

        ContentStatus.entries.forEach { from ->
            actions.forEach { (to, action) ->
                val allowed = from.canTransitionTo(to)
                test("$from 에서 $to 로 변경: ${if (allowed) "성공" else "INVALID_STATUS_TRANSITION"}") {
                    val content = contentIn(from)

                    if (allowed) {
                        shouldNotThrowAny { action(content) }
                        content.status shouldBe to
                    } else {
                        shouldThrow<BusinessException> { action(content) }
                            .errorCode shouldBe ContentErrorCode.INVALID_STATUS_TRANSITION
                        content.status shouldBe from
                    }
                }
            }
        }
    }

    context("발행 시각") {
        test("발행하면 전달한 시각이 기록된다") {
            contentIn(ContentStatus.DRAFT).also { it.publish(t1) }.publishedAt shouldBe t1
        }

        test("발행 취소해도 발행 시각은 유지된다") {
            contentIn(ContentStatus.PUBLISHED).also { it.unpublish() }.publishedAt shouldBe t1
        }

        test("재발행하면 최근 발행 시각으로 갱신된다") {
            contentIn(ContentStatus.UNPUBLISHED).also { it.publish(t2) }.publishedAt shouldBe t2
        }
    }

    context("정보 수정") {
        test("DRAFT, PUBLISHED, UNPUBLISHED 상태에서 제목과 설명을 교체한다") {
            listOf(ContentStatus.DRAFT, ContentStatus.PUBLISHED, ContentStatus.UNPUBLISHED).forEach { status ->
                val content = contentIn(status)

                content.updateInfo(" 새 제목 ", null)

                content.title shouldBe "새 제목"
                content.description shouldBe null
            }
        }

        test("DELETED 상태에서는 수정할 수 없다") {
            shouldThrow<BusinessException> { contentIn(ContentStatus.DELETED).updateInfo("새 제목", "설명") }
                .errorCode shouldBe ContentErrorCode.INVALID_STATUS_TRANSITION
        }

        test("잘못된 제목으로 수정하면 기존 값이 유지된다") {
            val content = contentIn(ContentStatus.DRAFT)

            shouldThrow<BusinessException> { content.updateInfo("", "새 설명") }

            content.title shouldBe "제목"
            content.description shouldBe "설명"
        }
    }
})