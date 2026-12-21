package com.example.model

enum class MetricStatus {
    AVAILABLE,
    UNAVAILABLE,
    UNSUPPORTED,
    RESTRICTED_BY_ANDROID,
    PERMISSION_DENIED,
    STALE,
    LOADING,
    ERROR
}

/**
 * Self-describing wrapper around every system metric to uphold strict data integrity.
 * Never silently substitutes unavailable or restricted values with placeholders.
 */
data class MetricResult<out T>(
    val value: T?,
    val unit: String = "",
    val source: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val status: MetricStatus = if (value != null) MetricStatus.AVAILABLE else MetricStatus.UNAVAILABLE,
    val detailMessage: String? = null
) {
    val isAvailable: Boolean
        get() = value != null && (status == MetricStatus.AVAILABLE || status == MetricStatus.STALE)

    val statusLabel: String
        get() = when (status) {
            MetricStatus.AVAILABLE -> "Live"
            MetricStatus.UNAVAILABLE -> "Unavailable"
            MetricStatus.UNSUPPORTED -> "Unsupported"
            MetricStatus.RESTRICTED_BY_ANDROID -> "Restricted by Android"
            MetricStatus.PERMISSION_DENIED -> "Permission required"
            MetricStatus.STALE -> "Stale sample"
            MetricStatus.LOADING -> "Sampling…"
            MetricStatus.ERROR -> "Error"
        }

    companion object {
        fun <T> available(
            value: T,
            unit: String = "",
            source: String,
            timestampMillis: Long = System.currentTimeMillis(),
            detailMessage: String? = null
        ) = MetricResult(
            value = value,
            unit = unit,
            source = source,
            timestampMillis = timestampMillis,
            status = MetricStatus.AVAILABLE,
            detailMessage = detailMessage
        )

        fun <T> stale(
            value: T,
            unit: String = "",
            source: String,
            timestampMillis: Long,
            detailMessage: String? = null
        ) = MetricResult(
            value = value,
            unit = unit,
            source = source,
            timestampMillis = timestampMillis,
            status = MetricStatus.STALE,
            detailMessage = detailMessage
        )

        fun <T> unavailable(
            source: String,
            detailMessage: String? = null,
            timestampMillis: Long = System.currentTimeMillis()
        ) = MetricResult<T>(
            value = null,
            source = source,
            timestampMillis = timestampMillis,
            status = MetricStatus.UNAVAILABLE,
            detailMessage = detailMessage
        )

        fun <T> unsupported(
            source: String,
            detailMessage: String? = null,
            timestampMillis: Long = System.currentTimeMillis()
        ) = MetricResult<T>(
            value = null,
            source = source,
            timestampMillis = timestampMillis,
            status = MetricStatus.UNSUPPORTED,
            detailMessage = detailMessage
        )

        fun <T> restricted(
            source: String,
            detailMessage: String? = "Blocked by Android security policy on this OS version.",
            timestampMillis: Long = System.currentTimeMillis()
        ) = MetricResult<T>(
            value = null,
            source = source,
            timestampMillis = timestampMillis,
            status = MetricStatus.RESTRICTED_BY_ANDROID,
            detailMessage = detailMessage
        )

        fun <T> permissionDenied(
            source: String,
            detailMessage: String? = null,
            timestampMillis: Long = System.currentTimeMillis()
        ) = MetricResult<T>(
            value = null,
            source = source,
            timestampMillis = timestampMillis,
            status = MetricStatus.PERMISSION_DENIED,
            detailMessage = detailMessage
        )

        fun <T> loading(source: String) = MetricResult<T>(
            value = null,
            source = source,
            status = MetricStatus.LOADING
        )

        fun <T> error(
            source: String,
            detailMessage: String?,
            timestampMillis: Long = System.currentTimeMillis()
        ) = MetricResult<T>(
            value = null,
            source = source,
            timestampMillis = timestampMillis,
            status = MetricStatus.ERROR,
            detailMessage = detailMessage
        )
    }
}
