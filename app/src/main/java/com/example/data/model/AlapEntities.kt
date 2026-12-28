package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ContactGroup(val id: String, val labelBn: String) {
    ALL("all", "সবাই"),
    FAMILY("family", "পরিবার"),
    FRIENDS("friends", "বন্ধু"),
    WORK("work", "কাজ");

    companion object {
        fun fromId(id: String): ContactGroup = entries.find { it.id == id } ?: FAMILY
    }
}

enum class CallDirection(val id: String) {
    OUTGOING("outgoing"),
    INCOMING("incoming"),
    MISSED("missed");

    companion object {
        fun fromId(id: String): CallDirection = entries.find { it.id == id } ?: OUTGOING
    }
}

@Entity(
    tableName = "contacts",
    indices = [Index(value = ["normalizedNumber"], unique = true)]
)
data class ContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phoneNumber: String,
    val normalizedNumber: String,
    val photoUri: String? = null,
    val presetAvatarKey: String? = null,
    val relationLabel: String = "",
    val groupId: String = ContactGroup.FAMILY.id,
    val isFavorite: Boolean = false,
    val isDeviceContact: Boolean = false,
    val avatarColorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "call_logs")
data class CallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactName: String? = null,
    val phoneNumber: String,
    val normalizedNumber: String,
    val photoUri: String? = null,
    val direction: String = CallDirection.OUTGOING.id,
    val durationSec: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val recordingId: Long? = null,
    val source: String = "app", // "app" or "device"
)

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val phoneNumber: String? = null,
    val contactName: String? = null,
    val filePath: String,
    val formatLabel: String = "M4A",
    val durationMs: Long = 0,
    val fileSizeBytes: Long = 0,
    val autoSavedOnCallEnd: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)
