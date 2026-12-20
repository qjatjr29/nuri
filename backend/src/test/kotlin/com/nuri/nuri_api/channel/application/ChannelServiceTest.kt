package com.nuri.nuri_api.channel.application

import com.nuri.nuri_api.channel.ChannelFixture
import com.nuri.nuri_api.channel.application.command.CreateChannelCommand
import com.nuri.nuri_api.channel.domain.Channel
import com.nuri.nuri_api.channel.domain.ChannelErrorCode
import com.nuri.nuri_api.channel.domain.ChannelRepository
import com.nuri.nuri_api.common.exception.BusinessException
import com.nuri.nuri_api.common.exception.CommonErrorCode
import com.nuri.nuri_api.user.application.UserService
import com.nuri.nuri_api.user.application.result.UserInfo
import com.nuri.nuri_api.user.domain.UserErrorCode
import com.nuri.nuri_api.user.domain.UserRole
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.*
import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.test.util.ReflectionTestUtils
import java.sql.SQLException
import java.util.*

class ChannelServiceTest : FunSpec({

    val channelRepository = mockk<ChannelRepository>()
    val userService = mockk<UserService>()
    val channelService = ChannelService(channelRepository, userService)

    beforeEach { clearMocks(channelRepository, userService) }

    fun userInfo(role: UserRole = UserRole.CREATOR) = UserInfo(
        id = 1L, email = "creator@example.com", nickname = "creator", role = role, profileImageUrl = null,
    )

    fun command(slug: String = "my-channel") =
        CreateChannelCommand(creatorId = 1L, name = "내 채널", slug = slug)

    // id는 DB가 채우는 값이라 저장 결과를 흉내 낼 때 직접 넣는다
    fun withId(channel: Channel, id: Long = 10L): Channel =
        channel.also { ReflectionTestUtils.setField(it, "id", id) }

    fun givenValidCreatorWithoutDuplicates() {
        every { userService.getUser(1L) } returns userInfo()
        every { channelRepository.existsByCreatorId(1L) } returns false
        every { channelRepository.existsBySlug(any()) } returns false
    }

    fun integrityViolation(sqlState: String) = DataIntegrityViolationException(
        "violation",
        ConstraintViolationException("violation", SQLException("violation", sqlState), "any_constraint"),
    )

    context("채널 생성") {
        test("CREATOR가 정상적으로 채널을 생성한다") {
            val saved = slot<Channel>()
            givenValidCreatorWithoutDuplicates()
            every { channelRepository.saveAndFlush(capture(saved)) } answers { withId(saved.captured) }

            val info = channelService.createChannel(command(slug = " My-Channel "))

            info.id shouldBe 10L
            info.creatorId shouldBe 1L
            info.slug shouldBe "my-channel"
        }

        test("존재하지 않는 사용자면 USER_NOT_FOUND 예외가 발생하고 저장하지 않는다") {
            every { userService.getUser(1L) } throws BusinessException(UserErrorCode.USER_NOT_FOUND)

            val e = shouldThrow<BusinessException> { channelService.createChannel(command()) }

            e.errorCode shouldBe UserErrorCode.USER_NOT_FOUND
            verify(exactly = 0) { channelRepository.saveAndFlush(any<Channel>()) }
        }

        listOf(UserRole.ADMIN, UserRole.USER).forEach { role ->
            test("$role 역할은 채널을 만들 수 없다") {
                every { userService.getUser(1L) } returns userInfo(role)

                val e = shouldThrow<BusinessException> { channelService.createChannel(command()) }

                e.errorCode shouldBe ChannelErrorCode.CREATOR_ROLE_REQUIRED
                verify(exactly = 0) { channelRepository.saveAndFlush(any<Channel>()) }
            }
        }

        test("이미 채널이 있는 크리에이터는 생성할 수 없다") {
            every { userService.getUser(1L) } returns userInfo()
            every { channelRepository.existsByCreatorId(1L) } returns true

            val e = shouldThrow<BusinessException> { channelService.createChannel(command()) }

            e.errorCode shouldBe ChannelErrorCode.CREATOR_ALREADY_HAS_CHANNEL
            verify(exactly = 0) { channelRepository.saveAndFlush(any<Channel>()) }
        }

        test("중복된 slug는 정규화한 값으로 검사해 차단한다") {
            every { userService.getUser(1L) } returns userInfo()
            every { channelRepository.existsByCreatorId(1L) } returns false
            every { channelRepository.existsBySlug("my-channel") } returns true

            val e = shouldThrow<BusinessException> { channelService.createChannel(command(" My-Channel ")) }

            e.errorCode shouldBe ChannelErrorCode.SLUG_ALREADY_EXISTS
        }

        test("형식이 잘못된 slug는 INVALID_SLUG 예외가 발생한다") {
            every { userService.getUser(1L) } returns userInfo()

            val e = shouldThrow<BusinessException> { channelService.createChannel(command("ab")) }

            e.errorCode shouldBe ChannelErrorCode.INVALID_SLUG
        }

        test("동시 요청으로 DB UNIQUE에 걸리면 CONFLICT로 변환된다") {
            givenValidCreatorWithoutDuplicates()
            every { channelRepository.saveAndFlush(any<Channel>()) } throws integrityViolation("23505")

            val e = shouldThrow<BusinessException> { channelService.createChannel(command()) }

            e.errorCode shouldBe CommonErrorCode.CONFLICT
        }

        test("UNIQUE가 아닌 무결성 오류(FK 등)는 변환하지 않고 그대로 던진다") {
            givenValidCreatorWithoutDuplicates()
            every { channelRepository.saveAndFlush(any<Channel>()) } throws integrityViolation("23503")

            shouldThrow<DataIntegrityViolationException> { channelService.createChannel(command()) }
        }
    }

    context("채널 조회") {
        test("ID로 채널을 조회한다") {
            every { channelRepository.findById(10L) } returns
                    Optional.of(withId(ChannelFixture.create(creatorId = 1L)))

            channelService.getChannel(10L).slug shouldBe "my-channel"
        }

        test("존재하지 않는 ID면 CHANNEL_NOT_FOUND 예외가 발생한다") {
            every { channelRepository.findById(999L) } returns Optional.empty()

            val e = shouldThrow<BusinessException> { channelService.getChannel(999L) }

            e.errorCode shouldBe ChannelErrorCode.CHANNEL_NOT_FOUND
        }

        test("slug는 정규화해서 조회한다") {
            every { channelRepository.findBySlug("my-channel") } returns
                    withId(ChannelFixture.create(creatorId = 1L))

            channelService.getChannelBySlug(" My-Channel ").id shouldBe 10L
        }

        test("존재하지 않는 slug면 CHANNEL_NOT_FOUND 예외가 발생한다") {
            every { channelRepository.findBySlug("none") } returns null

            val e = shouldThrow<BusinessException> { channelService.getChannelBySlug("none") }

            e.errorCode shouldBe ChannelErrorCode.CHANNEL_NOT_FOUND
        }
    }
})