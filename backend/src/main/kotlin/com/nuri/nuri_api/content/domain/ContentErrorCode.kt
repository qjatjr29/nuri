package com.nuri.nuri_api.content.domain

import com.nuri.nuri_api.common.exception.ErrorCode
import org.springframework.http.HttpStatus

enum class ContentErrorCode(
    override val status: HttpStatus,
    override val code: String,
    override val message: String,
) : ErrorCode {
    CONTENT_NOT_FOUND(HttpStatus.NOT_FOUND, "CONTENT-404", "콘텐츠를 찾을 수 없습니다."),
    INVALID_CONTENT_TITLE(HttpStatus.BAD_REQUEST, "CONTENT-400", "콘텐츠 제목은 1~200자여야 합니다."),
    INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT, "CONTENT-409", "허용되지 않는 상태 변경입니다."),
    NOT_CONTENT_OWNER(HttpStatus.FORBIDDEN, "CONTENT-403", "콘텐츠를 변경할 권한이 없습니다."),
    CONTENT_MEDIA_NOT_READY(HttpStatus.UNPROCESSABLE_ENTITY, "CONTENT-422", "미디어 준비가 완료되지 않았습니다."),
}