package com.nuri.nuri_api.content.domain

import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Slice
import org.springframework.data.jpa.repository.JpaRepository

interface ContentRepository : JpaRepository<Content, Long> {

    fun findByIdAndStatusNot(id: Long, status: ContentStatus): Content?

    fun findByIdAndStatus(id: Long, status: ContentStatus): Content?

    // 공개 목록용: idx_contents_channel_status_published 인덱스 사용, id는 동일 시각의 순서 고정
    fun findByChannelIdAndStatusOrderByPublishedAtDescIdDesc(
        channelId: Long,
        status: ContentStatus,
        pageable: Pageable,
    ): Slice<Content>
}