package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContactEntity
import com.example.data.model.ContactGroup
import com.example.ui.components.ContactAvatar
import com.example.ui.components.PRESET_AVATAR_LOTUS
import com.example.ui.components.PRESET_AVATAR_SUN
import com.example.ui.theme.RecordRed
import com.example.util.PhoneActions

private val quickRelations = listOf("মা", "বাবা", "স্ত্রী/স্বামী", "ভাই", "বোন", "বন্ধু", "অফিস")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactEditorSheet(
    existing: ContactEntity?,
    prefillPhone: String,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        name: String,
        phone: String,
        pickedPhotoUri: Uri?,
        currentPhotoUri: String?,
        presetAvatarKey: String?,
        relation: String,
        group: ContactGroup,
        isFavorite: Boolean,
        saveToDevice: Boolean,
    ) -> Unit,
    onDelete: ((ContactEntity) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var phone by remember(existing, prefillPhone) {
        mutableStateOf(existing?.phoneNumber ?: prefillPhone)
    }
    var relation by remember(existing) { mutableStateOf(existing?.relationLabel.orEmpty()) }
    var group by remember(existing) {
        mutableStateOf(existing?.let { ContactGroup.fromId(it.groupId) } ?: ContactGroup.FAMILY)
    }
    var isFavorite by remember(existing) { mutableStateOf(existing?.isFavorite ?: true) }
    var saveToDevice by remember(existing) { mutableStateOf(existing == null) }
    var pickedPhotoUri by remember(existing) { mutableStateOf<Uri?>(null) }
    var currentPhotoUri by remember(existing) { mutableStateOf(existing?.photoUri) }
    var presetAvatarKey by remember(existing) { mutableStateOf(existing?.presetAvatarKey) }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
            presetAvatarKey = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (existing == null) "নতুন প্রিয়জন সংরক্ষণ" else "যোগাযোগ সম্পাদনা",
                style = MaterialTheme.typography.headlineSmall,
            )

            Spacer(Modifier.height(18.dp))

            // Large photo avatar preview + tap to open Photo Picker
            ContactAvatar(
                name = name.ifBlank { "আ" },
                photoUri = pickedPhotoUri?.toString() ?: currentPhotoUri,
                presetAvatarKey = presetAvatarKey,
                colorIndex = PhoneActions.colorIndexFor(name + phone),
                size = 88.dp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    }
                    .testTag("contact_editor_avatar"),
            )

            Spacer(Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("pick_photo_button"),
            ) {
                Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_pick_photo))
            }

            Spacer(Modifier.height(10.dp))

            // Quick artistic emblem choices
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "বা আর্ট অ্যাভাটার:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                listOf(PRESET_AVATAR_LOTUS, PRESET_AVATAR_SUN).forEach { key ->
                    val selected = presetAvatarKey == key && pickedPhotoUri == null
                    ContactAvatar(
                        name = "",
                        presetAvatarKey = key,
                        size = 44.dp,
                        modifier = Modifier
                            .then(
                                if (selected) Modifier.border(
                                    2.dp,
                                    MaterialTheme.colorScheme.primary,
                                    CircleShape,
                                ) else Modifier,
                            )
                            .clip(CircleShape)
                            .clickable {
                                pickedPhotoUri = null
                                currentPhotoUri = null
                                presetAvatarKey = key
                            },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("নাম") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contact_name_input"),
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("ফোন নম্বর") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contact_phone_input"),
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = relation,
                onValueChange = { relation = it },
                label = { Text("সম্পর্ক (ঐচ্ছিক, যেমন: মা, বন্ধু)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(quickRelations) { label ->
                    FilterChip(
                        selected = relation == label,
                        onClick = { relation = if (relation == label) "" else label },
                        label = { Text(label) },
                        shape = RoundedCornerShape(50),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(ContactGroup.FAMILY, ContactGroup.FRIENDS, ContactGroup.WORK).forEach { g ->
                    FilterChip(
                        selected = group == g,
                        onClick = { group = g },
                        label = { Text(g.labelBn) },
                        shape = RoundedCornerShape(50),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("প্রিয়জন তালিকায় পিন করুন", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
            }

            if (existing == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("ফোনের কন্টাক্টেও সংরক্ষণ করুন", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = saveToDevice, onCheckedChange = { saveToDevice = it })
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    onSave(
                        existing?.id ?: 0L,
                        name,
                        phone,
                        pickedPhotoUri,
                        currentPhotoUri,
                        presetAvatarKey,
                        relation,
                        group,
                        isFavorite,
                        saveToDevice,
                    )
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_contact_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }

            if (existing != null && onDelete != null) {
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = {
                        onDelete(existing)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("delete_contact_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = RecordRed,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("যোগাযোগ মুছে ফেলুন", color = RecordRed)
                }
            }
        }
    }
}
