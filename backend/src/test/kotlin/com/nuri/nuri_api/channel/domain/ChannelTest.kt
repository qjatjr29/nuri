package com.nuri.nuri_api.channel.domain

import com.nuri.nuri_api.common.exception.BusinessException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class ChannelTest : FunSpec({

    fun create(slug: String, name: String = "내 채널") =
        Channel.create(creatorId = 1L, name = name, slug = slug)

    context("slug") {
        test("trim 후 소문자로 정규화된다") {
            create(" My-Channel ").slug shouldBe "my-channel"
        }

        test("길이 경계값(3자, 50자)은 허용된다") {
            create("abc").slug shouldBe "abc"
            create("a".repeat(50)).slug.length shouldBe 50
        }

        listOf("", "ab", "-abc", "abc-", "a--bc", "ab_c", "채널입니다", "a".repeat(51)).forEach { slug ->
            test("형식에 맞지 않는 값('$slug')은 INVALID_SLUG 예외가 발생한다") {
                shouldThrow<BusinessException> { create(slug) }.errorCode shouldBe ChannelErrorCode.INVALID_SLUG
            }
        }

        listOf("admin", "api", "login").forEach { slug ->
            test("예약어('$slug')는 RESERVED_SLUG 예외가 발생한다") {
                shouldThrow<BusinessException> { create(slug) }.errorCode shouldBe ChannelErrorCode.RESERVED_SLUG
            }
        }
    }

    context("name") {
        test("앞뒤 공백이 제거된다") {
            create("my-channel", name = "  내 채널  ").name shouldBe "내 채널"
        }

        test("비어 있으면 INVALID_NAME 예외가 발생한다") {
            shouldThrow<BusinessException> { create("my-channel", name = " ") }
                .errorCode shouldBe ChannelErrorCode.INVALID_NAME
        }

        test("100자를 넘으면 INVALID_NAME 예외가 발생한다") {
            shouldThrow<BusinessException> { create("my-channel", name = "a".repeat(101)) }
                .errorCode shouldBe ChannelErrorCode.INVALID_NAME
        }
    }

    context("정보 수정") {
        test("updateInfo는 이름·설명·배너를 바꾸고 slug와 creatorId는 유지한다") {
            val channel = create("my-channel")

            channel.updateInfo(" 새 이름 ", "새 소개", "https://example.com/b.png")

            channel.name shouldBe "새 이름"
            channel.description shouldBe "새 소개"
            channel.bannerImageUrl shouldBe "https://example.com/b.png"
            channel.slug shouldBe "my-channel"
            channel.creatorId shouldBe 1L
        }

        test("updateInfo에 잘못된 이름을 넣으면 INVALID_NAME 예외가 발생한다") {
            val channel = create("my-channel")

            shouldThrow<BusinessException> { channel.updateInfo("", null, null) }
                .errorCode shouldBe ChannelErrorCode.INVALID_NAME
        }
    }
})