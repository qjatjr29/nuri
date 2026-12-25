package com.nuri.nuri_api.media.domain

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface UploadSessionRepository : JpaRepository<UploadSession, Long> {

    // 완료·취소의 상태 확정용. 반드시 트랜잭션 안에서 호출해야 한다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from UploadSession s where s.id = :id")
    fun findByIdForUpdate(@Param("id") id: Long): UploadSession?
}