package com.example.util

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import com.example.data.model.FieldType
import com.example.data.model.VaultDocument
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DocumentFormatters {

    private val inputDatePatterns = listOf(
        "yyyy-MM-dd",
        "dd/MM/yyyy",
        "dd-MM-yyyy",
        "MM/dd/yyyy",
        "dd MMM yyyy",
        "MMM dd, yyyy",
    )

    fun maskSensitiveValue(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val cleanLength = trimmed.count { !it.isWhitespace() }
        if (cleanLength <= 4) {
            return "•".repeat(cleanLength.coerceAtLeast(4))
        }
        val tail = trimmed.filter { !it.isWhitespace() }.takeLast(4)
        return "•••• •••• $tail"
    }

    fun formatGroupedNumber(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.contains(' ') || trimmed.contains('-') || trimmed.length < 8) {
            return trimmed
        }
        if (!trimmed.all { it.isLetterOrDigit() }) {
            return trimmed
        }
        return trimmed.chunked(4).joinToString(" ")
    }

    fun formatDateConsistent(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        for (pattern in inputDatePatterns) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                }
                val parsed = parser.parse(trimmed)
                if (parsed != null) {
                    val out = SimpleDateFormat("dd MMM yyyy", Locale.US)
                    return out.format(parsed)
                }
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return trimmed
    }

    fun formatFieldDisplay(
        value: String,
        fieldType: FieldType,
        isSensitive: Boolean,
        isRevealed: Boolean,
    ): String {
        if (value.isBlank()) return ""
        if (isSensitive && !isRevealed) {
            return maskSensitiveValue(value)
        }
        return when (fieldType) {
            FieldType.NUMBER -> formatGroupedNumber(value)
            FieldType.DATE -> formatDateConsistent(value)
            FieldType.TEXT, FieldType.MULTILINE -> value.trim()
        }
    }

    fun formatDateFromMillis(millis: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date(millis))
    }

    fun formatCopyAllText(document: VaultDocument): String {
        val builder = StringBuilder()
        builder.append(document.title)
        builder.append(" (").append(document.category.displayName).append(")\n")
        document.nonBlankFields.forEach { field ->
            val formatted = when (field.fieldType) {
                FieldType.DATE -> formatDateConsistent(field.value)
                else -> field.value.trim()
            }
            builder.append(field.label).append(": ").append(formatted).append('\n')
        }
        return builder.toString().trimEnd()
    }

    fun formatRelativeTimestamp(epochMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        if (epochMs <= 0L) return "Never"
        val diff = (nowMs - epochMs).coerceAtLeast(0L)
        val minutes = diff / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 1L -> "Just now"
            minutes < 60L -> "${minutes}m ago"
            hours < 24L -> "${hours}h ago"
            days == 1L -> "Yesterday"
            days < 7L -> "${days}d ago"
            else -> SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(epochMs))
        }
    }

    fun formatStorageBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        if (kb < 1024.0) {
            return String.format(Locale.US, "%.1f KB", kb.coerceAtLeast(0.1))
        }
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }

    fun copyToClipboard(
        context: Context,
        label: String,
        value: String,
        isSensitive: Boolean,
    ) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText(label, value).apply {
            if (isSensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
            }
        }
        clipboard.setPrimaryClip(clip)
    }
}
