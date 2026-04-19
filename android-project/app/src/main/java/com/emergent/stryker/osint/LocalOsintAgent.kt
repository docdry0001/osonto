package com.emergent.stryker.osint

import com.emergent.stryker.domain.CorrelatedFact
import com.emergent.stryker.domain.Mention
import com.emergent.stryker.domain.OsintReport
import com.emergent.stryker.domain.OsintScan
import com.emergent.stryker.domain.Profile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID

/**
 * Local deterministic agent used as a graceful offline fallback when the
 * remote backend is unreachable. It mirrors the remote 5-step pipeline
 * (plan → collect → extract → correlate → report) but without an LLM,
 * using heuristics + public URL templates.
 */
object LocalOsintAgent {

    private val emailRe = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    private val domainRe = Regex("^(?!-)[A-Za-z0-9-]{1,63}(\\.[A-Za-z0-9-]{1,63})+$")
    private val usernameRe = Regex("^[A-Za-z0-9_.-]{2,32}$")

    fun classify(target: String): String {
        val t = target.trim()
        return when {
            emailRe.matches(t) -> "email"
            domainRe.matches(t) -> "domain"
            usernameRe.matches(t) && !t.contains(' ') -> "username"
            else -> "name"
        }
    }

    private val socialTemplates = listOf(
        "GitHub" to "https://github.com/%s",
        "Twitter/X" to "https://x.com/%s",
        "Reddit" to "https://www.reddit.com/user/%s",
        "Instagram" to "https://www.instagram.com/%s",
        "Mastodon" to "https://mastodon.social/@%s",
        "Keybase" to "https://keybase.io/%s",
    )

    suspend fun run(target: String): OsintScan = withContext(Dispatchers.Default) {
        val kind = classify(target)
        val plan = plan(target, kind)
        val profiles = if (kind == "username") {
            socialTemplates.map { (p, tmpl) ->
                Profile(
                    platform = p,
                    url = tmpl.format(target),
                    username = target,
                    confidence = "unverified",
                )
            }
        } else emptyList()

        val mentions = plan.map { q ->
            Mention(
                text = "Search query: $q",
                source = "planner",
                url = "https://duckduckgo.com/?q=${q.replace(' ', '+')}",
                confidence = "unverified",
            )
        }

        val correlated = if (kind == "email") {
            val local = target.substringBefore('@')
            listOf(
                CorrelatedFact(
                    fact = "Email local-part '$local' can be tried as username across common platforms.",
                    evidence = "Heuristic pivot from email to username.",
                    confidence = "likely",
                )
            )
        } else emptyList()

        val report = OsintReport(
            executive_summary = "Offline analysis for '$target' ($kind). Backend unreachable; " +
                    "results are heuristic only and MUST be treated as unverified leads.",
            possible_profiles = profiles,
            public_mentions = mentions,
            correlated_data = correlated,
            confidence_level = "low – offline fallback",
            sources = mentions.map { it.url },
        )

        OsintScan(
            id = UUID.randomUUID().toString(),
            target = target,
            kind = kind,
            created_at = Instant.now().toString(),
            plan = plan,
            report = report,
        )
    }

    private fun plan(target: String, kind: String): List<String> = when (kind) {
        "email" -> listOf(
            "\"$target\"",
            "\"${target.substringBefore('@')}\" leak",
            "\"$target\" site:pastebin.com",
        )
        "domain" -> listOf("site:$target", "\"$target\" whois", "\"$target\" breach")
        "username" -> listOf("\"$target\"", "\"$target\" github", "\"$target\" reddit")
        else -> listOf("\"$target\"", "\"$target\" linkedin", "\"$target\" cv")
    }
}
