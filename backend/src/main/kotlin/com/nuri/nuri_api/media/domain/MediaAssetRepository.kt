package com.nuri.nuri_api.media.domain

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface MediaAssetRepository : JpaRepository<MediaAsset, Long> {

    // 표시 순서가 같아도 결과가 항상 같도록 id로 한 번 더 정렬한다
    fun findAllByContentIdOrderByDisplayOrderAscIdAsc(contentId: Long): List<MediaAsset>

    fun countByContentIdAndAssetRoleAndStatusIn(
        contentId: Long,
        assetRole: AssetRole,
        statuses: Collection<MediaAssetStatus>,
    ): Long

    @Query("select max(m.displayOrder) from MediaAsset m where m.contentId = :contentId and m.assetRole = :role")
    fun findMaxDisplayOrder(@Param("contentId") contentId: Long, @Param("role") role: AssetRole): Int?
}