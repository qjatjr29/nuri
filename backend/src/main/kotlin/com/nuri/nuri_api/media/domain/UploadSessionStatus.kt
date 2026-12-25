package com.nuri.nuri_api.media.domain

enum class UploadSessionStatus {
    INITIATED, IN_PROGRESS, COMPLETED, ABORTED, EXPIRED, FAILED;

    /** 아직 종료되지 않아 업로드를 이어갈 수 있는 상태 */
    val isActive: Boolean get() = this == INITIATED || this == IN_PROGRESS

    fun canTransitionTo(next: UploadSessionStatus): Boolean = when (this) {
        INITIATED -> next == IN_PROGRESS || next == COMPLETED || next == ABORTED || next == EXPIRED || next == FAILED
        IN_PROGRESS -> next == COMPLETED || next == ABORTED || next == EXPIRED || next == FAILED
        COMPLETED, ABORTED, EXPIRED, FAILED -> false
    }
}