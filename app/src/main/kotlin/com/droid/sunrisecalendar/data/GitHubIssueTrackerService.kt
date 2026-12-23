package com.droid.sunrisecalendar.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class FeedbackReportType(
    val displayLabel: String,
    val githubLabel: String,
    val titlePrefix: String,
    val descriptionHint: String,
    val detailsLabel: String,
    val detailsPlaceholder: String
) {
    BUG_REPORT(
        displayLabel = "Bug Report",
        githubLabel = "bug",
        titlePrefix = "[Bug] ",
        descriptionHint = "Describe what went wrong and what you expected to happen...",
        detailsLabel = "Steps to Reproduce (optional)",
        detailsPlaceholder = "1. Open Golden Calendar\n2. Tap ...\n3. Notice ..."
    ),
    FEATURE_REQUEST(
        displayLabel = "Feature Request",
        githubLabel = "enhancement",
        titlePrefix = "[Feature] ",
        descriptionHint = "Describe the feature or improvement you would like to see...",
        detailsLabel = "Use Case / Why This Helps (optional)",
        detailsPlaceholder = "How would this make your daily schedule or workflow better?"
    )
}

data class FeedbackDiagnostics(
    val appVersion: String = "2.26.0",
    val androidVersion: String = "Android ${Build.VERSION.RELEASE ?: "Unknown"} (API ${Build.VERSION.SDK_INT})",
    val deviceModel: String = listOf(Build.MANUFACTURER, Build.MODEL)
        .filter { !it.isNullOrBlank() }
        .joinToString(" ")
        .ifBlank { "Android Device" },
    val layoutMode: String = "Auto-Detect",
    val themeMode: String = "System",
    val uiScalePercent: Int = 100
)

/**
 * Builds pre-filled GitHub Issue Tracker links and structured Markdown reports so Golden Calendar
 * users can submit bugs and feature requests directly into GitHub Issues for easy tracking.
 */
object GitHubIssueTrackerService {
    const val REPO_SLUG = "AeonZeroX/Golden-Calendar"
    const val ISSUES_LIST_URL = "https://github.com/$REPO_SLUG/issues"
    const val NEW_ISSUE_BASE_URL = "https://github.com/$REPO_SLUG/issues/new"

    fun resolveAppVersion(context: Context): String = runCatching {
        val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        pkgInfo.versionName?.takeIf { it.isNotBlank() } ?: "2.18.0"
    }.getOrDefault("2.18.0")

    fun buildIssueTitle(type: FeedbackReportType, rawTitle: String): String {
        val clean = rawTitle.trim()
        if (clean.isBlank()) {
            return when (type) {
                FeedbackReportType.BUG_REPORT -> "[Bug] Issue in Golden Calendar"
                FeedbackReportType.FEATURE_REQUEST -> "[Feature] Suggestion for Golden Calendar"
            }
        }
        return if (clean.startsWith("[", ignoreCase = true)) {
            clean
        } else {
            "${type.titlePrefix}$clean"
        }
    }

    fun buildIssueBodyMarkdown(
        type: FeedbackReportType,
        description: String,
        extraDetails: String = "",
        includeDiagnostics: Boolean = true,
        diagnostics: FeedbackDiagnostics = FeedbackDiagnostics()
    ): String = buildString {
        appendLine("## ${type.displayLabel}")
        appendLine(
            description.trim().ifBlank {
                when (type) {
                    FeedbackReportType.BUG_REPORT -> "_Please describe the issue you encountered._"
                    FeedbackReportType.FEATURE_REQUEST -> "_Please describe the feature you would like added._"
                }
            }
        )
        val cleanExtra = extraDetails.trim()
        if (cleanExtra.isNotBlank()) {
            appendLine()
            val sectionTitle = when (type) {
                FeedbackReportType.BUG_REPORT -> "Steps to Reproduce"
                FeedbackReportType.FEATURE_REQUEST -> "Use Case & Expected Benefit"
            }
            appendLine("### $sectionTitle")
            appendLine(cleanExtra)
        }
        if (includeDiagnostics) {
            appendLine()
            appendLine("### Environment (Auto-Filled by Golden Calendar)")
            appendLine("- **App:** Golden Calendar v${diagnostics.appVersion}")
            appendLine("- **Device:** ${diagnostics.deviceModel}")
            appendLine("- **OS:** ${diagnostics.androidVersion}")
            appendLine("- **Layout / Theme:** ${diagnostics.layoutMode} · ${diagnostics.themeMode} (${diagnostics.uiScalePercent}% scale)")
        }
    }.trim()

    fun buildNewIssueUrl(
        type: FeedbackReportType,
        title: String,
        description: String,
        extraDetails: String = "",
        includeDiagnostics: Boolean = true,
        diagnostics: FeedbackDiagnostics = FeedbackDiagnostics()
    ): String {
        val fullTitle = buildIssueTitle(type, title)
        val body = buildIssueBodyMarkdown(
            type = type,
            description = description,
            extraDetails = extraDetails,
            includeDiagnostics = includeDiagnostics,
            diagnostics = diagnostics
        )
        val encodedLabel = encodeQueryParam(type.githubLabel)
        val encodedTitle = encodeQueryParam(fullTitle)
        val encodedBody = encodeQueryParam(body)
        return "$NEW_ISSUE_BASE_URL?labels=$encodedLabel&title=$encodedTitle&body=$encodedBody"
    }

    fun launchUrl(context: Context, url: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    private fun encodeQueryParam(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
