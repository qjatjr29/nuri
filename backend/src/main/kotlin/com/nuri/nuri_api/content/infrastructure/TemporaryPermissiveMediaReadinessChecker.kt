package com.nuri.nuri_api.content.infrastructure

import com.nuri.nuri_api.content.application.port.MediaReadinessChecker
import com.nuri.nuri_api.content.domain.ContentType
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

@Component
class TemporaryMediaReadinessChecker(
    @Value("\${nuri.content.permissive-media-check:false}")
    private val permissive: Boolean,
) : MediaReadinessChecker {

    // TODO: MediaAsset 구현 시 삭제하고 media 쪽 어댑터로 교체한다.
    override fun isReady(contentId: Long, contentType: ContentType): Boolean = permissive
}