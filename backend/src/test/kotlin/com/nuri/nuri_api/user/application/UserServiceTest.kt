package com.nuri.nuri_api.user.application

import com.nuri.nuri_api.common.exception.BusinessException
import com.nuri.nuri_api.user.application.command.CreateUserCommand
import com.nuri.nuri_api.user.domain.User
import com.nuri.nuri_api.user.domain.UserErrorCode
import com.nuri.nuri_api.user.domain.UserRepository
import com.nuri.nuri_api.user.domain.UserRole
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.*
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.util.ReflectionTestUtils
import java.util.*

class UserServiceTest : FunSpec({

    val userRepository = mockk<UserRepository>()
    val passwordEncoder = mockk<PasswordEncoder>()
    val userService = UserService(userRepository, passwordEncoder)

    beforeEach { clearMocks(userRepository, passwordEncoder) }

    fun command(email: String = "creator@example.com", role: UserRole = UserRole.CREATOR) =
        CreateUserCommand(email = email, rawPassword = "password1234", nickname = "nick", role = role)

    // id는 DB가 채우는 값이라, 저장 결과를 흉내 낼 때 직접 넣어 준다
    fun withId(user: User, id: Long = 1L): User =
        user.also { ReflectionTestUtils.setField(it, "id", id) }

    test("이메일을 정규화하고 비밀번호를 해시해서 저장한다") {
        val saved = slot<User>()
        every { userRepository.existsByEmail("a@example.com") } returns false
        every { passwordEncoder.encode("password1234") } returns "encoded"
        every { userRepository.saveAndFlush(capture(saved)) } answers { withId(saved.captured) }

        val info = userService.createUser(command(" A@Example.com "))

        saved.captured.email shouldBe "a@example.com"
        saved.captured.passwordHash shouldBe "encoded"
        info.id shouldBe 1L
    }

    UserRole.entries.forEach { role ->
        test("$role 역할로 사용자를 생성할 수 있다") {
            val saved = slot<User>()
            every { userRepository.existsByEmail(any()) } returns false
            every { passwordEncoder.encode(any()) } returns "encoded"
            every { userRepository.saveAndFlush(capture(saved)) } answers { withId(saved.captured) }

            val info = userService.createUser(command(role = role))

            info.role shouldBe role
        }
    }

    test("이미 존재하는 이메일이면 저장하지 않고 예외가 발생한다") {
        every { userRepository.existsByEmail("a@example.com") } returns true

        val e = shouldThrow<BusinessException> { userService.createUser(command(" A@Example.com ")) }

        e.errorCode shouldBe UserErrorCode.EMAIL_ALREADY_EXISTS
        verify(exactly = 0) { userRepository.saveAndFlush(any()) }
    }

    test("동시 요청으로 UNIQUE 제약에 걸리면 EMAIL_ALREADY_EXISTS로 변환된다") {
        every { userRepository.existsByEmail(any()) } returns false
        every { passwordEncoder.encode(any()) } returns "encoded"
        every { userRepository.saveAndFlush(any()) } throws DataIntegrityViolationException("duplicate")

        val e = shouldThrow<BusinessException> { userService.createUser(command()) }

        e.errorCode shouldBe UserErrorCode.EMAIL_ALREADY_EXISTS
    }

    test("ID로 사용자를 조회한다") {
        val user = withId(User.create("a@example.com", "hash", "nick", UserRole.CREATOR))
        every { userRepository.findById(1L) } returns Optional.of(user)

        userService.getUser(1L).email shouldBe "a@example.com"
    }

    test("존재하지 않는 사용자를 조회하면 USER_NOT_FOUND 예외가 발생한다") {
        every { userRepository.findById(999L) } returns Optional.empty()

        val e = shouldThrow<BusinessException> { userService.getUser(999L) }

        e.errorCode shouldBe UserErrorCode.USER_NOT_FOUND
    }
})