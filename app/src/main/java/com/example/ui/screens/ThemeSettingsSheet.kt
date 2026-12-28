package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AlapSettings
import com.example.ui.theme.AlapThemePalette
import com.example.ui.theme.ThemeMode

private val innovativeFeatureIdeas = listOf(
    "ফ্লিপ-টু-মিউট" to "ফোন উল্টে রাখলেই রিংগার বা কল মিউট হয়ে যাবে।",
    "সিনিয়র বড় মোড" to "বয়স্ক প্রিয়জনদের জন্য বড় ফটো ও অতিরিক্ত বড় বাটন।",
    "কল রিমাইন্ডার নোট" to "কল কাটার পর ছোট্ট নোট বা পরে কল করার রিমাইন্ডার।",
    "ভয়েজ দিয়ে ডায়াল" to "শুধু 'মা-কে কল দাও' বললেই সঙ্গে সঙ্গে কল যাবে।",
    "কুইক মেসেজ টেমপ্লেট" to "'ব্যস্ত আছি, পরে কল করছি' এক ট্যাপে পাঠানোর সুবিধা।",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSettingsSheet(
    settings: AlapSettings,
    isDefaultDialer: Boolean,
    onRequestDefaultDialer: () -> Unit,
    onSelectPalette: (AlapThemePalette) -> Unit,
    onSelectMode: (ThemeMode) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleConfirmCall: (Boolean) -> Unit,
    onToggleCompactFavorites: (Boolean) -> Unit,
    onSaveEmergency: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var emergencyName by remember(settings.emergencyName) { mutableStateOf(settings.emergencyName) }
    var emergencyNumber by remember(settings.emergencyNumber) { mutableStateOf(settings.emergencyNumber) }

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
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = "থিম ও সহজ সেটিংস",
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "আপনার পছন্দমতো শান্ত রঙ ও প্রয়োজনীয় সুবিধা বেছে নিন",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(18.dp))

            // Mode chips (System / Light / Dark)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { onSelectMode(mode) },
                        label = { Text(mode.labelBn) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("theme_mode_${mode.id}"),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 4 Curated Color Themes grid (2x2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AlapThemePalette.entries.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { palette ->
                            val selected = settings.themePalette == palette
                            Surface(
                                onClick = { onSelectPalette(palette) },
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (selected) Modifier.border(
                                            2.dp,
                                            palette.previewColor,
                                            RoundedCornerShape(20.dp),
                                        ) else Modifier,
                                    )
                                    .testTag("theme_palette_${palette.id}"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.previewColor),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.previewAccent)
                                                    .border(2.dp, Color.White, CircleShape),
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = palette.previewColor,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = palette.titleBn,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = palette.subtitleBn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(14.dp))

            // Default Phone App status & 1-tap toggle
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneInTalk,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("ডিফল্ট ফোন অ্যাপ", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (isDefaultDialer) "চালু আছে — কল সরাসরি Kotha (কথা)-তেই হয়"
                                else "চালু করলে অন্য অ্যাপে যেতে হবে না",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (!isDefaultDialer) {
                        OutlinedButton(
                            onClick = onRequestDefaultDialer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("settings_set_default_dialer_button"),
                        ) {
                            Text("সেট করুন")
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "চালু আছে",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            SettingsSwitchRow(
                title = "কল কেটে গেলে অটো সেভ",
                subtitle = "চলমান রেকর্ডিং কল শেষ হওয়ার সাথে সাথে সংরক্ষিত হবে",
                checked = settings.autoSaveOnCallEnd,
                onCheckedChange = onToggleAutoSave,
                tag = "setting_autosave_switch",
            )
            SettingsSwitchRow(
                title = "কল করার আগে নিশ্চিতকরণ",
                subtitle = "ভুল করে কল যাওয়া রোধ করতে সহায়ক",
                checked = settings.confirmBeforeCall,
                onCheckedChange = onToggleConfirmCall,
                tag = "setting_confirm_switch",
            )
            SettingsSwitchRow(
                title = "কম্প্যাক্ট প্রিয়জন গ্রিড",
                subtitle = "এক সাথে বেশি প্রিয়জনের ছবি দেখুন",
                checked = settings.compactFavorites,
                onCheckedChange = onToggleCompactFavorites,
                tag = "setting_compact_switch",
            )
            SettingsSwitchRow(
                title = "হ্যাপটিক ভাইব্রেশন",
                subtitle = "ডায়াল ও সুয়াইপে হালকা স্পর্শ অনুভূতি",
                checked = settings.hapticsEnabled,
                onCheckedChange = onToggleHaptics,
                tag = "setting_haptics_switch",
            )

            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(16.dp))

            Text(
                text = "জরুরি এসওএস নম্বর",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = emergencyName,
                    onValueChange = { emergencyName = it },
                    label = { Text("নাম") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = emergencyNumber,
                    onValueChange = { emergencyNumber = it },
                    label = { Text("নম্বর") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.2f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onSaveEmergency(emergencyName, emergencyNumber) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("জরুরি নম্বর সেভ করুন")
            }

            Spacer(Modifier.height(22.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(16.dp))

            // Suggested extra innovative ideas card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "অতিরিক্ত অভিনব ফিচারের পরামর্শ",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    innovativeFeatureIdeas.forEach { (title, desc) ->
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(
                                text = "• $title",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
        )
    }
}
