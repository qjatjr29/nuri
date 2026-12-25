package com.nuri.nuri_api.media.domain

enum class MediaAssetStatus {
    PENDING, UPLOADING, UPLOADED, PROCESSING, READY, FAILED;

    fun canTransitionTo(next: MediaAssetStatus): Boolean = when (this) {
        PENDING -> next == UPLOADING || next == UPLOADED || next == FAILED
        UPLOADING -> next == UPLOADED || next == FAILED
        UPLOADED -> next == PROCESSING || next == READY || next == FAILED
        PROCESSING -> next == READY || next == FAILED
        READY, FAILED -> false
    }

    companion object {
        /**
         * 업로드가 확정된 상태.
         *
         * ORIGINAL 개수 제한과 발행 준비 판단의 공통 후보 집합이다.
         * 단, 두 판단의 최종 기준은 서로 다르다.
         */
        val CONFIRMED: Set<MediaAssetStatus> =
            setOf(UPLOADED, PROCESSING, READY)
    }
}