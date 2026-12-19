package com.nuri.nuri_api.user.application

import com.nuri.nuri_api.common.exception.BusinessException
import com.nuri.nuri_api.user.application.command.CreateUserCommand
import com.nuri.nuri_api.user.application.result.UserInfo
import com.nuri.nuri_api.user.domain.User
import com.nuri.nuri_api.user.domain.UserErrorCode
import com.nuri.nuri_api.user.domain.UserRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
) {

    @Transactional
    fun createUser(command: CreateUserCommand): UserInfo {
        val email = command.email.trim().lowercase()
        if (userRepository.existsByEmail(email)) {
            throw BusinessException(UserErrorCode.EMAIL_ALREADY_EXISTS)
        }

        val user = User.create(
            email = email,
            passwordHash = passwordEncoder.encode(command.rawPassword)!!,
            nickname = command.nickname,
            role = command.role,
            profileImageUrl = command.profileImageUrl,
        )

        /**
         * saveAndFlush를 쓴 이유는 UNIQUE 위반을 이 메서드 안에서 바로 잡기 위해서예요.
         * 그냥 save면 커밋 시점에 터져서 catch가 동작하지 않아요.
         */
        return try {
            UserInfo.from(userRepository.saveAndFlush(user))
        } catch (e: DataIntegrityViolationException) {
            // existsByEmail 이후 동시 요청이 먼저 저장한 경우 (UNIQUE 제약)
            throw BusinessException(UserErrorCode.EMAIL_ALREADY_EXISTS, cause = e)
        }
    }

    @Transactional(readOnly = true)
    fun getUser(id: Long): UserInfo =
        userRepository.findById(id)
            .map(UserInfo::from)
            .orElseThrow { BusinessException(UserErrorCode.USER_NOT_FOUND) }
}