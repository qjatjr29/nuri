package com.nuri.nuri_api.media.domain

import com.nuri.nuri_api.common.exception.BusinessException
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant

class UploadSessionTest : FunSpec({

    val now = Instant.parse("2026-12-20T00:00:00Z")
    val expiresAt = now.plusSeconds(1200)

    fun sessionIn(status: UploadSessionStatus): UploadSession = UploadSession.initiate(1L, expiresAt).also {
        when (status) {
            UploadSessionStatus.INITIATED -> Unit
            UploadSessionStatus.IN_PROGRESS -> it.markInProgress()
            UploadSessionStatus.COMPLETED -> it.complete(now)
            UploadSessionStatus.ABORTED -> it.abort()
            UploadSessionStatus.EXPIRED -> it.expire()
            UploadSessionStatus.FAILED -> it.fail()
        }
    }

    test("생성하면 INITIATED 상태이고 완료 시각과 업로드 ID는 비어 있다") {
        val session = UploadSession.initiate(1L, expiresAt)

        session.status shouldBe UploadSessionStatus.INITIATED
        session.isActive() shouldBe true
        session.completedAt shouldBe null
        session.providerUploadId shouldBe null
    }

    test("완료하면 완료 시각이 기록되고 더 이상 진행 중이 아니다") {
        val session = sessionIn(UploadSessionStatus.INITIATED).also { it.complete(now) }

        session.completedAt shouldBe now
        session.isActive() shouldBe false
    }

    test("만료 시각 정각까지는 만료가 아니고 1초라도 지나면 만료다") {
        val session = UploadSession.initiate(1L, expiresAt)

        session.isExpired(expiresAt) shouldBe false
        session.isExpired(expiresAt.plusSeconds(1)) shouldBe true
    }

    context("상태 전이") {
        val actions = mapOf<UploadSessionStatus, (UploadSession) -> Unit>(
            UploadSessionStatus.IN_PROGRESS to { it.markInProgress() },
            UploadSessionStatus.COMPLETED to { it.complete(now) },
            UploadSessionStatus.ABORTED to { it.abort() },
            UploadSessionStatus.EXPIRED to { it.expire() },
            UploadSessionStatus.FAILED to { it.fail() },
        )

        UploadSessionStatus.entries.forEach { from ->
            actions.forEach { (to, action) ->
                val allowed = from.canTransitionTo(to)
                test("$from 에서 $to 로 변경: ${if (allowed) "성공" else "INVALID_UPLOAD_STATUS_TRANSITION"}") {
                    val session = sessionIn(from)

                    if (allowed) {
                        shouldNotThrowAny { action(session) }
                        session.status shouldBe to
                    } else {
                        shouldThrow<BusinessException> { action(session) }
                            .errorCode shouldBe MediaErrorCode.INVALID_UPLOAD_STATUS_TRANSITION
                        session.status shouldBe from
                    }
                }
            }
        }
    }
})