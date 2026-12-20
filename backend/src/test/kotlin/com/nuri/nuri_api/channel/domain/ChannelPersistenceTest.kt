package com.nuri.nuri_api.channel.domain

import com.nuri.nuri_api.channel.ChannelFixture
import com.nuri.nuri_api.support.JpaIntegrationTest
import com.nuri.nuri_api.user.UserFixture
import com.nuri.nuri_api.user.domain.UserRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.extensions.ApplyExtension
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import jakarta.persistence.EntityManager
import org.springframework.dao.DataIntegrityViolationException

@ApplyExtension(SpringExtension::class)
@JpaIntegrationTest
class ChannelPersistenceTest(
    channelRepository: ChannelRepository,
    userRepository: UserRepository,
    em: EntityManager,
) : FunSpec({

    fun saveCreator(email: String = "creator@example.com"): Long =
        userRepository.saveAndFlush(UserFixture.create(email = email)).id!!

    test("채널을 저장하고 다시 읽으면 필드가 복원된다") {
        val creatorId = saveCreator()
        val id = channelRepository.saveAndFlush(
            Channel.create(creatorId, "내 채널", "my-channel", "소개", "https://example.com/banner.png")
        ).id!!
        em.clear()

        val found = channelRepository.findById(id).get()

        found.creatorId shouldBe creatorId
        found.name shouldBe "내 채널"
        found.slug shouldBe "my-channel"
        found.description shouldBe "소개"
        found.bannerImageUrl shouldBe "https://example.com/banner.png"
    }

    test("저장하면 생성·수정 시각이 기록되고 행위자는 비어 있다") {
        val id = channelRepository.saveAndFlush(ChannelFixture.create(saveCreator())).id!!
        em.clear()

        val found = channelRepository.findById(id).get()

        found.createdAt.shouldNotBeNull()
        found.updatedAt.shouldNotBeNull()
        found.createdBy.shouldBeNull()
        found.updatedBy.shouldBeNull()
    }

    test("creatorId와 slug로 조회할 수 있다") {
        val creatorId = saveCreator()
        channelRepository.saveAndFlush(ChannelFixture.create(creatorId, slug = "find-me"))
        em.clear()

        channelRepository.findByCreatorId(creatorId)?.slug shouldBe "find-me"
        channelRepository.findBySlug("find-me")?.creatorId shouldBe creatorId
        channelRepository.existsByCreatorId(creatorId) shouldBe true
        channelRepository.existsBySlug("none-exists") shouldBe false
    }

    test("존재하지 않는 creator_id는 FK 제약으로 저장이 거부된다") {
        shouldThrow<DataIntegrityViolationException> {
            channelRepository.saveAndFlush(ChannelFixture.create(creatorId = Long.MAX_VALUE))
        }
    }

    test("같은 creator_id로 두 번째 채널은 UNIQUE 제약으로 거부된다") {
        val creatorId = saveCreator()
        channelRepository.saveAndFlush(ChannelFixture.create(creatorId, slug = "first-channel"))

        shouldThrow<DataIntegrityViolationException> {
            channelRepository.saveAndFlush(ChannelFixture.create(creatorId, slug = "second-channel"))
        }
    }

    test("같은 slug는 UNIQUE 제약으로 거부된다") {
        channelRepository.saveAndFlush(ChannelFixture.create(saveCreator("a@example.com"), slug = "same-slug"))

        shouldThrow<DataIntegrityViolationException> {
            channelRepository.saveAndFlush(ChannelFixture.create(saveCreator("b@example.com"), slug = "same-slug"))
        }
    }
})