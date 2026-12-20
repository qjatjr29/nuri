package com.nuri.nuri_api.content.application.port

import com.nuri.nuri_api.content.domain.ContentType

/** 발행 가능한 미디어가 준비됐는지 확인하는 포트. 구현은 media 도메인이 제공한다. */
interface MediaReadinessChecker {
    fun isReady(contentId: Long, contentType: ContentType): Boolean
}