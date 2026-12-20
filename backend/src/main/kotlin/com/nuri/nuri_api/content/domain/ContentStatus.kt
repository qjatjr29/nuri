package com.nuri.nuri_api.content.domain

enum class ContentStatus {
    DRAFT,
    PUBLISHED,
    UNPUBLISHED,
    DELETED;

    fun canTransitionTo(next: ContentStatus): Boolean = when (this) {
        DRAFT -> next == PUBLISHED || next == DELETED
        PUBLISHED -> next == UNPUBLISHED || next == DELETED
        UNPUBLISHED -> next == PUBLISHED || next == DELETED
        DELETED -> false
    }
}