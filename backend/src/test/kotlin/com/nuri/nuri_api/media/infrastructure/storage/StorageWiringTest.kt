package com.nuri.nuri_api.media.infrastructure.storage

import com.nuri.nuri_api.media.application.port.MediaStoragePort
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import java.time.Clock
import java.util.function.Supplier

class StorageWiringTest : FunSpec({

    fun runner() = ApplicationContextRunner()
        .withBean(Clock::class.java, Supplier { Clock.systemUTC() })

    test("설정이 없으면 메모리 스토리지는 등록되지 않는다") {
        runner()
            .withUserConfiguration(InMemoryMediaStorage::class.java)
            .run { context ->
                context.getBeansOfType(MediaStoragePort::class.java).size shouldBe 0
            }
    }

    test("type이 s3처럼 다른 값이어도 메모리 스토리지는 등록되지 않는다") {
        runner()
            .withUserConfiguration(InMemoryMediaStorage::class.java)
            .withPropertyValues("nuri.storage.type=s3")
            .run { context ->
                context.getBeansOfType(MediaStoragePort::class.java).size shouldBe 0
            }
    }

    test("type=memory이면 메모리 스토리지가 등록된다") {
        runner()
            .withUserConfiguration(InMemoryMediaStorage::class.java)
            .withPropertyValues("nuri.storage.type=memory")
            .run { context ->
                context.getBean(MediaStoragePort::class.java).shouldBeInstanceOf<InMemoryMediaStorage>()
            }
    }

    test("prod 프로필에서 memory를 선택하면 기동이 실패한다") {
        runner()
            .withUserConfiguration(StorageProfileGuard::class.java)
            .withPropertyValues("nuri.storage.type=memory", "spring.profiles.active=prod")
            .run { context ->
                context.startupFailure.shouldNotBeNull()
            }
    }

    test("local 프로필에서 memory는 기동된다") {
        runner()
            .withUserConfiguration(StorageProfileGuard::class.java)
            .withPropertyValues("nuri.storage.type=memory", "spring.profiles.active=local")
            .run { context ->
                context.startupFailure shouldBe null
            }
    }

    test("prod 프로필에서 memory가 아닌 설정은 기동된다") {
        runner()
            .withUserConfiguration(StorageProfileGuard::class.java)
            .withPropertyValues("nuri.storage.type=s3", "spring.profiles.active=prod")
            .run { context ->
                context.startupFailure shouldBe null
            }
    }
})