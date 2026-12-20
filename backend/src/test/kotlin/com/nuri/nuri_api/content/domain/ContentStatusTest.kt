package com.nuri.nuri_api.content.domain

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class ContentStatusTest : FunSpec({

    val allowed = mapOf(
        ContentStatus.DRAFT to setOf(ContentStatus.PUBLISHED, ContentStatus.DELETED),
        ContentStatus.PUBLISHED to setOf(ContentStatus.UNPUBLISHED, ContentStatus.DELETED),
        ContentStatus.UNPUBLISHED to setOf(ContentStatus.PUBLISHED, ContentStatus.DELETED),
        ContentStatus.DELETED to emptySet(),
    )

    ContentStatus.entries.forEach { from ->
        ContentStatus.entries.forEach { to ->
            val expected = to in allowed.getValue(from)
            test("$from -> $to 는 ${if (expected) "허용" else "거부"}된다") {
                from.canTransitionTo(to) shouldBe expected
            }
        }
    }
})