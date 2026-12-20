package com.nuri.nuri_api.common.response

import com.fasterxml.jackson.annotation.JsonInclude

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ApiResponse<T>(
    val success: Boolean,
    val data: T? = null,
    val error: ErrorBody? = null,
) {
    data class ErrorBody(
        val code: String,
        val message: String,
        val details: List<FieldErrorDetail>? = null,
    )

    data class FieldErrorDetail(
        val field: String,
        val message: String,
    )

    companion object {
        fun <T> ok(data: T): ApiResponse<T> = ApiResponse(success = true, data = data)

        fun ok(): ApiResponse<Unit> = ApiResponse(success = true)

        fun error(
            code: String,
            message: String,
            details: List<FieldErrorDetail>? = null,
        ): ApiResponse<Nothing> =
            ApiResponse(success = false, error = ErrorBody(code, message, details))
    }
}