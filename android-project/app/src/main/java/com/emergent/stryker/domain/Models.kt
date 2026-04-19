package com.emergent.stryker.domain

import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val platform: String = "",
    val url: String = "",
    val username: String = "",
    val confidence: String = "unverified",
)

@Serializable
data class Mention(
    val text: String = "",
    val source: String = "",
    val url: String = "",
    val confidence: String? = null,
)

@Serializable
data class CorrelatedFact(
    val fact: String = "",
    val evidence: String = "",
    val confidence: String = "unverified",
)

@Serializable
data class OsintReport(
    val executive_summary: String = "",
    val possible_profiles: List<Profile> = emptyList(),
    val public_mentions: List<Mention> = emptyList(),
    val correlated_data: List<CorrelatedFact> = emptyList(),
    val confidence_level: String = "low",
    val sources: List<String> = emptyList(),
)

@Serializable
data class OsintScan(
    val id: String,
    val target: String,
    val kind: String,
    val created_at: String,
    val plan: List<String> = emptyList(),
    val report: OsintReport = OsintReport(),
)

@Serializable
data class OsintScanSummary(
    val id: String,
    val target: String,
    val kind: String,
    val created_at: String,
    val confidence_level: String? = null,
)

enum class Confidence(val wire: String, val label: String) {
    VERIFIED("verified", "Verified"),
    LIKELY("likely", "Likely"),
    UNVERIFIED("unverified", "Unverified");

    companion object {
        fun from(s: String?): Confidence = when (s?.lowercase()?.trim()) {
            "verified" -> VERIFIED
            "likely" -> LIKELY
            else -> UNVERIFIED
        }
    }
}
