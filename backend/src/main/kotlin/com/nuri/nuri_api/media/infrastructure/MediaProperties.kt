package com.nuri.nuri_api.media.infrastructure

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.util.unit.DataSize
import java.time.Duration

@ConfigurationProperties(prefix = "nuri.media")
data class MediaProperties(
    val maxImageSize: DataSize = DataSize.ofMegabytes(20),
    val maxSingleVideoSize: DataSize = DataSize.ofMegabytes(50),
    val maxImagesPerContent: Int = 10,
    val presignedUrlTtl: Duration = Duration.ofMinutes(15),
    val uploadSessionTtl: Duration = Duration.ofMinutes(20),
) {
    init {
        require(maxImageSize.toBytes() > 0) { "nuri.media.max-image-size 는 0보다 커야 합니다." }
        require(maxSingleVideoSize.toBytes() > 0) { "nuri.media.max-single-video-size 는 0보다 커야 합니다." }
        require(maxImagesPerContent >= 1) { "nuri.media.max-images-per-content 는 1 이상이어야 합니다." }
        require(!presignedUrlTtl.isZero && !presignedUrlTtl.isNegative) { "nuri.media.presigned-url-ttl 은 0보다 길어야 합니다." }
        // 세션이 URL보다 길어야 "URL 만료 후 완료 요청 유예"가 생긴다
        require(uploadSessionTtl >= presignedUrlTtl) { "nuri.media.upload-session-ttl 은 presigned-url-ttl 이상이어야 합니다." }
    }
}