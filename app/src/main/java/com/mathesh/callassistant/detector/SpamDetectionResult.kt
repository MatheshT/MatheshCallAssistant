package com.mathesh.callassistant.detector

data class SpamDetectionResult(
    val isSpam: Boolean,
    val confidence: Int,
    val category: String,
    val reasons: List<String>
) {
    val summaryReason: String
        get() = reasons.joinToString(" • ").ifBlank { category }
}
