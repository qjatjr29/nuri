package com.nuri.nuri_api.media.domain

import com.nuri.nuri_api.common.exception.ErrorCode
import org.springframework.http.HttpStatus

enum class MediaErrorCode(
    override val status: HttpStatus,
    override val code: String,
    override val message: String,
) : ErrorCode {
    MEDIA_ASSET_NOT_FOUND(HttpStatus.NOT_FOUND, "MEDIA-404", "미디어를 찾을 수 없습니다."),
    UPLOAD_SESSION_NOT_FOUND(HttpStatus.NOT_FOUND, "MEDIA-404-UPLOAD", "업로드 세션을 찾을 수 없습니다."),
    INVALID_MEDIA_ASSET(HttpStatus.BAD_REQUEST, "MEDIA-400", "미디어 정보가 올바르지 않습니다."),
    INVALID_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "MEDIA-415", "지원하지 않는 파일 형식입니다."),
    MEDIA_SIZE_EXCEEDED(HttpStatus.PAYLOAD_TOO_LARGE, "MEDIA-413", "파일 크기가 허용 범위를 초과했습니다."),
    MEDIA_COUNT_EXCEEDED(HttpStatus.CONFLICT, "MEDIA-409-COUNT", "콘텐츠에 추가할 수 있는 미디어 수를 초과했습니다."),
    MEDIA_LOCKED_BY_PUBLISHED_CONTENT(HttpStatus.CONFLICT, "MEDIA-409-PUBLISHED", "발행된 콘텐츠의 미디어는 변경할 수 없습니다."),
    INVALID_MEDIA_STATUS_TRANSITION(HttpStatus.CONFLICT, "MEDIA-409", "허용되지 않는 미디어 상태 변경입니다."),
    INVALID_UPLOAD_STATUS_TRANSITION(HttpStatus.CONFLICT, "MEDIA-409-UPLOAD", "허용되지 않는 업로드 세션 상태 변경입니다."),
    INVALID_UPLOAD_SESSION_STATE(HttpStatus.CONFLICT, "MEDIA-409-SESSION", "진행 중인 업로드 세션이 아닙니다."),
    UPLOAD_SESSION_EXPIRED(HttpStatus.GONE, "MEDIA-410", "업로드 세션이 만료되었습니다."),
    MEDIA_OBJECT_NOT_FOUND(HttpStatus.UNPROCESSABLE_ENTITY, "MEDIA-422-NOTFOUND", "업로드된 파일을 찾을 수 없습니다."),
    MEDIA_METADATA_MISMATCH(HttpStatus.UNPROCESSABLE_ENTITY, "MEDIA-422-MISMATCH", "업로드된 파일이 요청한 정보와 일치하지 않습니다."),
    MEDIA_STORAGE_ERROR(HttpStatus.SERVICE_UNAVAILABLE, "MEDIA-503", "파일 저장소에 일시적인 문제가 있습니다."),
}