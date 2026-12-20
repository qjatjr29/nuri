package com.nuri.nuri_api.channel.domain

import com.nuri.nuri_api.common.exception.ErrorCode
import org.springframework.http.HttpStatus

enum class ChannelErrorCode(
    override val status: HttpStatus,
    override val code: String,
    override val message: String,
) : ErrorCode {
    CHANNEL_NOT_FOUND(HttpStatus.NOT_FOUND, "CHANNEL-404", "채널을 찾을 수 없습니다."),
    INVALID_NAME(HttpStatus.BAD_REQUEST, "CHANNEL-400-NAME", "채널 이름은 1~100자여야 합니다."),
    INVALID_SLUG(HttpStatus.BAD_REQUEST, "CHANNEL-400-SLUG", "slug 형식이 올바르지 않습니다."),
    RESERVED_SLUG(HttpStatus.BAD_REQUEST, "CHANNEL-400-RESERVED", "사용할 수 없는 slug입니다."),
    CREATOR_ROLE_REQUIRED(HttpStatus.UNPROCESSABLE_ENTITY, "CHANNEL-422", "CREATOR 역할의 사용자만 채널을 가질 수 있습니다."),
    CREATOR_ALREADY_HAS_CHANNEL(HttpStatus.CONFLICT, "CHANNEL-409-CREATOR", "이미 채널을 보유한 크리에이터입니다."),
    SLUG_ALREADY_EXISTS(HttpStatus.CONFLICT, "CHANNEL-409-SLUG", "이미 사용 중인 slug입니다."),
}