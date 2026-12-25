package com.nuri.nuri_api.media.infrastructure

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import org.springframework.boot.context.properties.bind.Binder
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource
import java.time.Duration

class MediaPropertiesTest : FunSpec({

    test("기본값은 정책과 같다") {
        val properties = MediaProperties()

        properties.maxImageSize.toBytes() shouldBe 20L * 1024 * 1024
        properties.maxSingleVideoSize.toBytes() shouldBe 50L * 1024 * 1024
        properties.maxImagesPerContent shouldBe 10
        properties.presignedUrlTtl shouldBe Duration.ofMinutes(15)
        properties.uploadSessionTtl shouldBe Duration.ofMinutes(20)
    }

    test("세션 TTL이 URL TTL보다 짧으면 기동을 거부한다") {
        shouldThrow<IllegalArgumentException> {
            MediaProperties(presignedUrlTtl = Duration.ofMinutes(20), uploadSessionTtl = Duration.ofMinutes(15))
        }
    }

    test("0 이하의 값은 거부한다") {
        shouldThrow<IllegalArgumentException> { MediaProperties(maxImagesPerContent = 0) }
        shouldThrow<IllegalArgumentException> { MediaProperties(presignedUrlTtl = Duration.ZERO) }
    }

    test("설정 파일 값이 바이트 정수와 기간 문자열 모두로 바인딩된다") {
        val source = MapConfigurationPropertySource(
            mapOf(
                "nuri.media.max-image-size" to "20971520",
                "nuri.media.max-single-video-size" to "50MB",
                "nuri.media.max-images-per-content" to "5",
                "nuri.media.presigned-url-ttl" to "10m",
                "nuri.media.upload-session-ttl" to "30m",
            )
        )

        val bound = Binder(source).bind("nuri.media", MediaProperties::class.java).get()

        bound.maxImageSize.toBytes() shouldBe 20971520L
        bound.maxSingleVideoSize.toBytes() shouldBe 50L * 1024 * 1024
        bound.maxImagesPerContent shouldBe 5
        bound.presignedUrlTtl shouldBe Duration.ofMinutes(10)
        bound.uploadSessionTtl shouldBe Duration.ofMinutes(30)
    }

    test("설정이 없으면 기본값으로 바인딩된다") {
        val bound = Binder(MapConfigurationPropertySource(emptyMap<String, String>()))
            .bindOrCreate("nuri.media", MediaProperties::class.java)

        bound shouldBe MediaProperties()
    }
})