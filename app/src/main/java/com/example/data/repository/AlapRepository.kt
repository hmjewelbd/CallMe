package com.example.data.repository

import android.Manifest
import android.content.ContentProviderOperation
import android.content.Context
import android.provider.CallLog
import android.provider.ContactsContract
import com.example.data.local.AlapDao
import com.example.data.local.AlapPreferences
import com.example.data.local.AlapSettings
import com.example.data.model.CallDirection
import com.example.data.model.CallLogEntity
import com.example.data.model.ContactEntity
import com.example.data.model.ContactGroup
import com.example.data.model.RecordingEntity
import com.example.media.SavedRecordingResult
import com.example.ui.theme.AlapThemePalette
import com.example.ui.theme.ThemeMode
import com.example.util.PhoneActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class AlapRepository(
    private val context: Context,
    private val dao: AlapDao,
    private val preferences: AlapPreferences,
) {
    val contacts: Flow<List<ContactEntity>> = dao.observeContacts()
    val callLogs: Flow<List<CallLogEntity>> = dao.observeCallLogs()
    val recordings: Flow<List<RecordingEntity>> = dao.observeRecordings()
    val settings: Flow<AlapSettings> = preferences.settings

    suspend fun saveContact(
        existingId: Long = 0,
        name: String,
        phoneNumber: String,
        photoUri: String?,
        presetAvatarKey: String?,
        relationLabel: String,
        group: ContactGroup,
        isFavorite: Boolean,
        alsoSaveToDevice: Boolean,
    ): Long = withContext(Dispatchers.IO) {
        val normalized = PhoneActions.normalizeNumber(phoneNumber)
        val existing = if (existingId > 0) null else dao.findContactByNumber(normalized)
        val targetId = if (existingId > 0) existingId else existing?.id ?: 0L

        val entity = ContactEntity(
            id = targetId,
            name = name.trim(),
            phoneNumber = phoneNumber.trim(),
            normalizedNumber = normalized,
            photoUri = photoUri ?: existing?.photoUri,
            presetAvatarKey = if (photoUri != null) null else (presetAvatarKey ?: existing?.presetAvatarKey),
            relationLabel = relationLabel.trim(),
            groupId = group.id,
            isFavorite = isFavorite,
            isDeviceContact = existing?.isDeviceContact ?: false,
            avatarColorIndex = PhoneActions.colorIndexFor(name.trim() + normalized),
        )
        val savedId = dao.upsertContact(entity)

        if (alsoSaveToDevice && PhoneActions.hasPermission(context, Manifest.permission.WRITE_CONTACTS)) {
            writeToDeviceContacts(entity.name, entity.phoneNumber)
        }
        savedId
    }

    suspend fun toggleFavorite(contact: ContactEntity) = withContext(Dispatchers.IO) {
        dao.setFavorite(contact.id, !contact.isFavorite)
    }

    suspend fun deleteContact(contact: ContactEntity) = withContext(Dispatchers.IO) {
        dao.deleteContact(contact)
    }

    suspend fun findContactByNumber(number: String): ContactEntity? = withContext(Dispatchers.IO) {
        dao.findContactByNumber(PhoneActions.normalizeNumber(number))
    }

    suspend fun logOutgoingCall(
        phoneNumber: String,
        contactName: String? = null,
        photoUri: String? = null,
    ): Long = withContext(Dispatchers.IO) {
        val normalized = PhoneActions.normalizeNumber(phoneNumber)
        val matched = dao.findContactByNumber(normalized)
        dao.insertCallLog(
            CallLogEntity(
                contactName = contactName?.takeIf { it.isNotBlank() } ?: matched?.name,
                phoneNumber = phoneNumber.trim(),
                normalizedNumber = normalized,
                photoUri = photoUri ?: matched?.photoUri,
                direction = CallDirection.OUTGOING.id,
                durationSec = 0,
                timestamp = System.currentTimeMillis(),
                source = "app",
            ),
        )
    }

    suspend fun deleteCallLog(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteCallLogById(id)
    }

    suspend fun attachRecordingToCall(callLogId: Long, recordingId: Long) = withContext(Dispatchers.IO) {
        dao.attachRecordingToCall(callLogId, recordingId)
    }

    suspend fun saveRecordingMetadata(result: SavedRecordingResult): Long = withContext(Dispatchers.IO) {
        dao.insertRecording(
            RecordingEntity(
                title = result.title,
                phoneNumber = result.phoneNumber,
                contactName = result.contactName,
                filePath = result.filePath,
                formatLabel = "M4A",
                durationMs = result.durationMs,
                fileSizeBytes = result.fileSizeBytes,
                autoSavedOnCallEnd = result.autoSavedOnCallEnd,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun renameRecording(id: Long, newTitle: String) = withContext(Dispatchers.IO) {
        val clean = newTitle.trim()
        if (clean.isNotEmpty()) {
            dao.renameRecording(id, clean)
        }
    }

    suspend fun deleteRecording(recording: RecordingEntity) = withContext(Dispatchers.IO) {
        runCatching { File(recording.filePath).delete() }
        dao.deleteRecordingById(recording.id)
    }

    /** Imports real contacts and attached contact photos from the Android ContactsProvider. */
    suspend fun syncDeviceContacts(): Int = withContext(Dispatchers.IO) {
        if (!PhoneActions.hasPermission(context, Manifest.permission.READ_CONTACTS)) return@withContext 0
        val imported = mutableListOf<ContactEntity>()
        val seen = mutableSetOf<String>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
            ContactsContract.CommonDataKinds.Phone.STARRED,
        )

        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                val starIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.STARRED)

                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIdx)?.trim().orEmpty()
                    val number = cursor.getString(numIdx)?.trim().orEmpty()
                    if (name.isEmpty() || number.isEmpty()) continue
                    val normalized = PhoneActions.normalizeNumber(number)
                    if (!seen.add(normalized)) continue

                    val photo = cursor.getString(photoIdx)
                    val starred = cursor.getInt(starIdx) == 1
                    imported.add(
                        ContactEntity(
                            name = name,
                            phoneNumber = number,
                            normalizedNumber = normalized,
                            photoUri = photo,
                            groupId = if (starred) ContactGroup.FAMILY.id else ContactGroup.FRIENDS.id,
                            isFavorite = starred,
                            isDeviceContact = true,
                            avatarColorIndex = PhoneActions.colorIndexFor(name + normalized),
                        ),
                    )
                }
            }
        }

        if (imported.isNotEmpty()) {
            dao.insertContactsIgnore(imported)
        }
        imported.size
    }

    /** Reads real recent call history from Android CallLog.Calls provider. */
    suspend fun syncDeviceCallLogs(): Int = withContext(Dispatchers.IO) {
        if (!PhoneActions.hasPermission(context, Manifest.permission.READ_CALL_LOG)) return@withContext 0
        val logs = mutableListOf<CallLogEntity>()

        val projection = arrayOf(
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.NUMBER,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.CACHED_PHOTO_URI,
        )

        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC",
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val numIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val durIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)
                val photoIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_PHOTO_URI)

                var count = 0
                while (cursor.moveToNext() && count < 80) {
                    val number = cursor.getString(numIdx)?.trim().orEmpty()
                    if (number.isEmpty()) continue
                    val type = cursor.getInt(typeIdx)
                    val direction = when (type) {
                        CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING
                        CallLog.Calls.MISSED_TYPE,
                        CallLog.Calls.REJECTED_TYPE,
                        -> CallDirection.MISSED
                        else -> CallDirection.OUTGOING
                    }
                    val normalized = PhoneActions.normalizeNumber(number)
                    val matched = dao.findContactByNumber(normalized)
                    logs.add(
                        CallLogEntity(
                            contactName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: matched?.name,
                            phoneNumber = number,
                            normalizedNumber = normalized,
                            photoUri = cursor.getString(photoIdx) ?: matched?.photoUri,
                            direction = direction.id,
                            durationSec = cursor.getLong(durIdx),
                            timestamp = cursor.getLong(dateIdx),
                            source = "device",
                        ),
                    )
                    count++
                }
            }
        }

        if (logs.isNotEmpty()) {
            dao.clearDeviceCallLogs()
            dao.insertCallLogs(logs)
        }
        logs.size
    }

    private fun writeToDeviceContacts(name: String, phone: String) {
        runCatching {
            val ops = ArrayList<ContentProviderOperation>()
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build(),
            )
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
                    )
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name)
                    .build(),
            )
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
                    )
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone)
                    .withValue(
                        ContactsContract.CommonDataKinds.Phone.TYPE,
                        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE,
                    )
                    .build(),
            )
            context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
        }
    }

    // Settings updates
    suspend fun setThemePalette(palette: AlapThemePalette) = preferences.setThemePalette(palette)
    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    suspend fun setAutoSaveOnCallEnd(enabled: Boolean) = preferences.setAutoSaveOnCallEnd(enabled)
    suspend fun setHapticsEnabled(enabled: Boolean) = preferences.setHapticsEnabled(enabled)
    suspend fun setConfirmBeforeCall(enabled: Boolean) = preferences.setConfirmBeforeCall(enabled)
    suspend fun setCompactFavorites(enabled: Boolean) = preferences.setCompactFavorites(enabled)
    suspend fun setEmergencyContact(name: String, number: String) =
        preferences.setEmergencyContact(name, number)
}
