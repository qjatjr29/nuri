package com.nuri.nuri_api.user.domain

import com.nuri.nuri_api.common.exception.BusinessException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class UserTest : FunSpec({

    test("이메일은 앞뒤 공백 제거 후 소문자로 정규화된다") {
        val user = User.create(
            email = " Creator@Example.com ",
            passwordHash = "hash",
            nickname = "creator",
            role = UserRole.CREATOR,
        )

        user.email shouldBe "creator@example.com"
    }

    test("닉네임이 비어 있으면 INVALID_NICKNAME 예외가 발생한다") {
        val e = shouldThrow<BusinessException> {
            User.create(email = "a@b.com", passwordHash = "hash", nickname = " ", role = UserRole.USER)
        }

        e.errorCode shouldBe UserErrorCode.INVALID_NICKNAME
    }
})