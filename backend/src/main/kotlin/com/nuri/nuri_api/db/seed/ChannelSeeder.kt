package com.nuri.nuri_api.db.seed

import com.nuri.nuri_api.channel.application.ChannelService
import com.nuri.nuri_api.channel.application.command.CreateChannelCommand
import com.nuri.nuri_api.channel.domain.ChannelRepository
import com.nuri.nuri_api.user.domain.UserRepository
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component

@Component
@Profile("local", "dev")
@Order(2)
class ChannelSeeder(
    private val channelService: ChannelService,
    private val channelRepository: ChannelRepository,
    private val userRepository: UserRepository,
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        val creator = userRepository.findByEmail("creator@nuri.local")
        if (creator == null) {
            log.warn("creator@nuri.local 사용자가 없어 채널 시드를 건너뜁니다.")
            return
        }
        val creatorId = requireNotNull(creator.id)
        if (channelRepository.existsByCreatorId(creatorId)) return

        channelService.createChannel(
            CreateChannelCommand(
                creatorId = creatorId,
                name = "누리 데모 채널",
                slug = "nuri-demo",
                description = "개발용 데모 채널입니다.",
            )
        )
        log.info("Seeded channel: nuri-demo")
    }
}