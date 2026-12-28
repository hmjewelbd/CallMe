package com.example.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.text.format.DateUtils
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object PhoneActions {

    fun normalizeNumber(raw: String): String {
        val cleaned = raw.filter { it.isDigit() || it == '+' }
        return if (cleaned.length > 10 && !cleaned.startsWith("+")) {
            cleaned.takeLast(10)
        } else if (cleaned.startsWith("+880") && cleaned.length >= 13) {
            cleaned.removePrefix("+88")
        } else {
            cleaned.ifEmpty { raw.trim() }
        }
    }

    fun placeCall(context: Context, number: String): Boolean {
        val safeNumber = number.trim().filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (safeNumber.isEmpty()) return false

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE,
        ) == PackageManager.PERMISSION_GRANTED

        val action = if (hasCallPermission) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:${Uri.encode(safeNumber)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            val dialFallback = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(safeNumber)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(dialFallback)
                true
            }.getOrDefault(false)
        }
    }

    fun sendSms(context: Context, number: String, body: String = ""): Boolean {
        val safeNumber = number.trim().filter { it.isDigit() || it == '+' }
        if (safeNumber.isEmpty()) return false

        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(safeNumber)}")).apply {
            if (body.isNotEmpty()) putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun shareRecording(context: Context, filePath: String, title: String): Boolean {
        val file = File(filePath)
        if (!file.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    /** Copies a Photo Picker URI into app-private filesDir so it remains accessible across restarts. */
    fun copyPhotoToAppStorage(context: Context, sourceUri: Uri): String? {
        return runCatching {
            val dir = File(context.filesDir, "contact_photos").apply { mkdirs() }
            val target = File(dir, "photo_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(target).toString()
        }.getOrNull()
    }

    fun hasPermission(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun formatDuration(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        val hours = minutes / 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes % 60, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }

    fun formatRelativeTime(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp
        return when {
            diff < 60_000L -> "এইমাত্র"
            diff < 3_600_000L -> "${(diff / 60_000L)} মি. আগে"
            DateUtils.isToday(timestamp) ->
                SimpleDateFormat("hh:mm a", Locale.US).format(Date(timestamp))
            diff < 48 * 3_600_000L ->
                "গতকাল • ${SimpleDateFormat("hh:mm a", Locale.US).format(Date(timestamp))}"
            else ->
                SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(timestamp))
        }
    }

    fun colorIndexFor(seed: String): Int = abs(seed.hashCode()) % 6

    fun initialFor(name: String): String {
        val trimmed = name.trim()
        return if (trimmed.isEmpty()) "#" else trimmed.take(1).uppercase(Locale.getDefault())
    }
}
