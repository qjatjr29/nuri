package com.nuri.nuri_api.common.exception

import com.nuri.nuri_api.common.response.ApiResponse
import jakarta.validation.ConstraintViolationException
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(BusinessException::class)
    fun handleBusiness(e: BusinessException): ResponseEntity<ApiResponse<Nothing>> {
        log.warn("BusinessException: code={}, message={}", e.errorCode.code, e.message)
        return build(e.errorCode, e.message)
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(e: MethodArgumentNotValidException): ResponseEntity<ApiResponse<Nothing>> {
        val details = e.bindingResult.fieldErrors.map {
            ApiResponse.FieldErrorDetail(it.field, it.defaultMessage ?: "올바르지 않은 값입니다.")
        }
        return build(CommonErrorCode.VALIDATION_FAILED, details = details)
    }

    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraint(e: ConstraintViolationException): ResponseEntity<ApiResponse<Nothing>> {
        val details = e.constraintViolations.map {
            ApiResponse.FieldErrorDetail(it.propertyPath.toString(), it.message)
        }
        return build(CommonErrorCode.VALIDATION_FAILED, details = details)
    }

    @ExceptionHandler(HttpMessageNotReadableException::class, MethodArgumentTypeMismatchException::class)
    fun handleBadRequest(e: Exception): ResponseEntity<ApiResponse<Nothing>> {
        log.warn("Bad request: {}", e.message)
        return build(CommonErrorCode.INVALID_REQUEST)
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun handleMethodNotAllowed(e: HttpRequestMethodNotSupportedException): ResponseEntity<ApiResponse<Nothing>> =
        build(CommonErrorCode.METHOD_NOT_ALLOWED)

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(e: Exception): ResponseEntity<ApiResponse<Nothing>> {
        log.error("Unhandled exception", e)
        return build(CommonErrorCode.INTERNAL_ERROR)
    }

    private fun build(
        errorCode: ErrorCode,
        message: String = errorCode.message,
        details: List<ApiResponse.FieldErrorDetail>? = null,
    ): ResponseEntity<ApiResponse<Nothing>> =
        ResponseEntity
            .status(errorCode.status)
            .body(ApiResponse.error(errorCode.code, message, details))
}