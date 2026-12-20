package com.nuri.nuri_api.channel.domain

import org.springframework.data.jpa.repository.JpaRepository

interface ChannelRepository : JpaRepository<Channel, Long> {
    fun findByCreatorId(creatorId: Long): Channel?
    fun findBySlug(slug: String): Channel?
    fun existsByCreatorId(creatorId: Long): Boolean
    fun existsBySlug(slug: String): Boolean
}