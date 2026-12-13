package com.nuri.nuri_api

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class FirstKotestTest : FunSpec({

    test("Kotest 테스트 환경이 정상적으로 동작한다") {
        val result = 1 + 1

        result shouldBe 2
    }
})