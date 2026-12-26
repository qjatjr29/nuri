package com.nuri.nuri_api.media.infrastructure.storage

import com.nuri.nuri_api.media.application.port.UploadUrlRequest
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldEndWith
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class InMemoryMediaStorageTest : FunSpec({

    val now = Instant.parse("2026-12-20T00:00:00Z")
    val storage = InMemoryMediaStorage(Clock.fixed(now, ZoneOffset.UTC))

    test("업로드 URL은 키를 포함하고 PUT과 Content-Type 헤더, URL 만료 시각을 돌려준다") {
        val upload = storage.createUploadUrl(
            UploadUrlRequest(
                "media/1/a.png",
                "image/png",
                1024L,
                Duration.ofMinutes(15)
            )
        )

        upload.url shouldEndWith "media/1/a.png"
        upload.method shouldBe "PUT"
        upload.headers shouldBe mapOf("Content-Type" to "image/png")
        upload.expiresAt shouldBe now.plus(Duration.ofMinutes(15))
    }

    test("객체가 없으면 null이고 올린 뒤에는 크기와 형식이 조회된다") {
        storage.getObjectMetadata("media/1/b.png") shouldBe null

        storage.putObject("media/1/b.png", 2048L, "image/png")

        storage.getObjectMetadata("media/1/b.png")?.contentLength shouldBe 2048L
        storage.getObjectMetadata("media/1/b.png")?.contentType shouldBe "image/png"
    }

    test("삭제하면 조회되지 않고 없는 객체를 삭제해도 예외가 없다") {
        storage.putObject("media/1/c.png", 1L, "image/png")

        storage.deleteObject("media/1/c.png")
        storage.deleteObject("media/1/c.png")

        storage.getObjectMetadata("media/1/c.png") shouldBe null
    }
})