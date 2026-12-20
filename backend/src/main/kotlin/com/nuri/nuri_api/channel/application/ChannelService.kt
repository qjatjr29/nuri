package com.nuri.nuri_api.channel.application

import com.nuri.nuri_api.channel.application.command.CreateChannelCommand
import com.nuri.nuri_api.channel.application.result.ChannelInfo
import com.nuri.nuri_api.channel.domain.Channel
import com.nuri.nuri_api.channel.domain.ChannelErrorCode
import com.nuri.nuri_api.channel.domain.ChannelRepository
import com.nuri.nuri_api.common.exception.BusinessException
import com.nuri.nuri_api.common.exception.CommonErrorCode
import com.nuri.nuri_api.user.application.UserService
import com.nuri.nuri_api.user.domain.UserRole
import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ChannelService(
    private val channelRepository: ChannelRepository,
    private val userService: UserService,
) {

    @Transactional
    fun createChannel(command: CreateChannelCommand): ChannelInfo {
        val creator = userService.getUser(command.creatorId)

        if (creator.role != UserRole.CREATOR) {
            throw BusinessException(ChannelErrorCode.CREATOR_ROLE_REQUIRED)
        }

        val channel = Channel.create(
            creatorId = command.creatorId,
            name = command.name,
            slug = command.slug,
            description = command.description,
            bannerImageUrl = command.bannerImageUrl,
        )

        if (channelRepository.existsByCreatorId(command.creatorId)) {
            throw BusinessException(ChannelErrorCode.CREATOR_ALREADY_HAS_CHANNEL)
        }
        if (channelRepository.existsBySlug(channel.slug)) {
            throw BusinessException(ChannelErrorCode.SLUG_ALREADY_EXISTS)
        }

        return try {
            ChannelInfo.from(channelRepository.saveAndFlush(channel))
        } catch (e: DataIntegrityViolationException) {
            // 사전 검사 이후 동시 요청이 먼저 저장한 경우 (DB UNIQUE가 최종 방어선).
            // UNIQUE 위반만 변환하고, FK 등 예상 못 한 무결성 오류는 그대로 던진다.
            if (!isUniqueViolation(e)) throw e
            throw BusinessException(CommonErrorCode.CONFLICT, cause = e)
        }
    }

    @Transactional(readOnly = true)
    fun getChannel(id: Long): ChannelInfo =
        channelRepository.findById(id)
            .map(ChannelInfo::from)
            .orElseThrow { BusinessException(ChannelErrorCode.CHANNEL_NOT_FOUND) }

    @Transactional(readOnly = true)
    fun getChannelBySlug(slug: String): ChannelInfo =
        channelRepository.findBySlug(slug.trim().lowercase())?.let(ChannelInfo::from)
            ?: throw BusinessException(ChannelErrorCode.CHANNEL_NOT_FOUND)

    // PostgreSQL SQLState 23505 = unique_violation
    private fun isUniqueViolation(e: DataIntegrityViolationException): Boolean =
        generateSequence<Throwable>(e) { it.cause }
            .filterIsInstance<ConstraintViolationException>()
            .any { it.sqlState == "23505" }
}