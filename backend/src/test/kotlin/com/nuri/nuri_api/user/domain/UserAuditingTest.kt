package com.nuri.nuri_api.user.domain

import com.nuri.nuri_api.support.JpaIntegrationTest
import com.nuri.nuri_api.user.UserFixture
import io.kotest.core.extensions.ApplyExtension
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import jakarta.persistence.EntityManager

@ApplyExtension(SpringExtension::class)
@JpaIntegrationTest
class UserPersistenceTest(
    userRepository: UserRepository,
    em: EntityManager,
) : FunSpec({

    // 저장 후 영속성 컨텍스트를 비워서 DB에 실제로 저장된 값을 읽어온다
    fun saveAndReload(user: User = UserFixture.create()): User {
        val id = userRepository.saveAndFlush(user).id!!
        em.clear()
        return userRepository.findById(id).get()
    }

    context("매핑") {
        UserRole.entries.forEach { role ->
            test("$role 역할이 DB에 문자열로 저장되고 복원된다") {
                val user = saveAndReload(
                    UserFixture.create(email = "${role.name.lowercase()}@example.com", role = role)
                )

                user.role shouldBe role
                user.status shouldBe UserStatus.ACTIVE
            }
        }
    }

    context("Auditing") {
        test("저장하면 생성·수정 시각이 DB에 기록된다") {
            val user = saveAndReload()

            user.createdAt.shouldNotBeNull()
            user.updatedAt.shouldNotBeNull()
        }

        test("인증 전에는 행위자(createdBy, updatedBy)가 비어 있다") {
            val user = saveAndReload()

            user.createdBy.shouldBeNull()
            user.updatedBy.shouldBeNull()
        }

        test("수정하면 updatedAt만 갱신되고 createdAt은 유지된다") {
            val user = saveAndReload()
            val createdAt = user.createdAt!!
            val updatedAt = user.updatedAt!!

            Thread.sleep(20)
            user.changeNickname("renamed")
            em.flush()

            user.createdAt shouldBe createdAt
            user.updatedAt!! shouldBeGreaterThan updatedAt
        }

        test("변경 없이 저장해도 updatedAt은 바뀌지 않는다") {
            val user = saveAndReload()
            val updatedAt = user.updatedAt

            Thread.sleep(20)
            userRepository.saveAndFlush(user)
            em.clear()

            userRepository.findById(user.id!!).get().updatedAt shouldBe updatedAt
        }
    }
})