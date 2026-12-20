package com.nuri.nuri_api.db.seed

import com.nuri.nuri_api.user.application.UserService
import com.nuri.nuri_api.user.application.command.CreateUserCommand
import com.nuri.nuri_api.user.domain.UserRepository
import com.nuri.nuri_api.user.domain.UserRole
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component

@Component
@Profile("local", "dev")
@Order(1)
class UserSeeder(
    private val userService: UserService,
    private val userRepository: UserRepository,
    @Value("\${nuri.dev-seed.password}") private val password: String,
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        seed("admin@nuri.local", "admin", UserRole.ADMIN)
        seed("creator@nuri.local", "creator", UserRole.CREATOR)
        seed("user@nuri.local", "user", UserRole.USER)
    }

    private fun seed(email: String, nickname: String, role: UserRole) {
        if (userRepository.existsByEmail(email)) return

        userService.createUser(
            CreateUserCommand(
                email = email,
                rawPassword = password,
                nickname = nickname,
                role = role,
            )
        )
        log.info("Seeded {} user: {}", role, email)
    }
}