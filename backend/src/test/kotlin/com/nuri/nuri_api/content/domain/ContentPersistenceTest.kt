package com.nuri.nuri_api.content.domain

import com.nuri.nuri_api.channel.ChannelFixture
import com.nuri.nuri_api.channel.domain.ChannelRepository
import com.nuri.nuri_api.content.ContentFixture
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
import org.springframework.data.domain.PageRequest
import java.time.Instant

@ApplyExtension(SpringExtension::class)
@JpaIntegrationTest
class ContentPersistenceTest(
    contentRepository: ContentRepository,
    channelRepository: ChannelRepository,
    userRepository: UserRepository,
    em: EntityManager,
) : FunSpec({

    fun saveChannel(): Long {
        val creatorId = userRepository.saveAndFlush(UserFixture.create()).id!!
        return channelRepository.saveAndFlush(ChannelFixture.create(creatorId)).id!!
    }

    test("콘텐츠를 저장하고 다시 읽으면 필드와 enum이 복원된다") {
        val channelId = saveChannel()
        val published = Instant.parse("2026-12-20T00:00:00Z")
        val content = ContentFixture.create(channelId, contentType = ContentType.VIDEO).also { it.publish(published) }
        val id = contentRepository.saveAndFlush(content).id!!
        em.clear()

        val found = contentRepository.findById(id).get()

        found.channelId shouldBe channelId
        found.contentType shouldBe ContentType.VIDEO
        found.status shouldBe ContentStatus.PUBLISHED
        found.publishedAt shouldBe published
    }

    test("저장하면 생성·수정 시각이 기록되고 행위자는 비어 있다") {
        val id = contentRepository.saveAndFlush(ContentFixture.create(saveChannel())).id!!
        em.clear()

        val found = contentRepository.findById(id).get()

        found.createdAt.shouldNotBeNull()
        found.updatedAt.shouldNotBeNull()
        found.createdBy.shouldBeNull()
    }

    test("존재하지 않는 channel_id는 FK 제약으로 저장이 거부된다") {
        shouldThrow<DataIntegrityViolationException> {
            contentRepository.saveAndFlush(ContentFixture.create(channelId = Long.MAX_VALUE))
        }
    }

    test("삭제된 콘텐츠는 상태 제외 조회에서 빠지고 공개 단건 조회에서도 빠진다") {
        val channelId = saveChannel()
        val id = contentRepository.saveAndFlush(
            ContentFixture.create(channelId).also { it.publish(Instant.parse("2026-12-20T00:00:00Z")); it.delete() }
        ).id!!
        em.clear()

        contentRepository.findByIdAndStatusNot(id, ContentStatus.DELETED).shouldBeNull()
        contentRepository.findByIdAndStatus(id, ContentStatus.PUBLISHED).shouldBeNull()
    }

    test("공개 목록은 PUBLISHED만 publishedAt 내림차순, 같으면 id 내림차순으로 조회된다") {
        val channelId = saveChannel()
        val dec19 = Instant.parse("2026-12-19T00:00:00Z")
        val dec20 = Instant.parse("2026-12-20T00:00:00Z")

        fun save(title: String, publishedAt: Instant?, finish: (Content) -> Unit = {}): Long {
            val content = ContentFixture.create(channelId, title = title)
            publishedAt?.let { content.publish(it) }
            finish(content)
            return contentRepository.saveAndFlush(content).id!!
        }

        val b = save("B", dec19)
        val c = save("C", dec19)
        val a = save("A", dec20)
        save("초안", null)
        save("비공개", dec20) { it.unpublish() }
        em.clear()

        val slice = contentRepository.findByChannelIdAndStatusOrderByPublishedAtDescIdDesc(
            channelId, ContentStatus.PUBLISHED, PageRequest.of(0, 2),
        )

        slice.content.map { it.id } shouldBe listOf(a, c)
        slice.hasNext() shouldBe true
    }
})