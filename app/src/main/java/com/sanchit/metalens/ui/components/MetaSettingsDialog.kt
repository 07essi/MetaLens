package com.sanchit.metalens.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.sanchit.metalens.metadata.MetaExifInjector
import com.sanchit.metalens.metadata.MetaGlassesPresets
import com.sanchit.metalens.metadata.MetaSettingsStore
import com.sanchit.metalens.ui.theme.DarkCard
import com.sanchit.metalens.ui.theme.MetaBlue
import com.sanchit.metalens.ui.theme.StatusGreen

@Composable
fun MetaSettingsDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedPreset by remember { mutableStateOf(MetaExifInjector.selectedPreset) }
    var metaAppId by remember { mutableStateOf(MetaExifInjector.metaAppId) }
    var burnInBadge by remember { mutableStateOf(MetaExifInjector.burnInPillBadge) }
    var autoCrop3by4 by remember { mutableStateOf(MetaExifInjector.autoCrop3by4) }
    var exportVideoAsMov by remember { mutableStateOf(MetaExifInjector.exportVideoAsMov) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(24.dp)),
            color = DarkCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = "🕶️ Meta Glasses Profile",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Select Smart Glasses Model:",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(8.dp))

                MetaGlassesPresets.ALL.forEach { preset ->
                    val isSelected = selectedPreset.id == preset.id
                    val isOakley = preset.id.startsWith("oakley_")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) Color.White.copy(alpha = 0.1f)
                                else Color.White.copy(alpha = 0.03f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) {
                                    if (isOakley) Color(0xFFFF6B00) else MetaBlue
                                } else {
                                    Color.Transparent
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedPreset = preset }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selectedPreset = preset },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = if (isOakley) Color(0xFFFF6B00) else MetaBlue
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.displayName,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = preset.badgeSubtitle,
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3:4 Portrait Sensor Crop Toggle
                SettingToggleRow(
                    title = "📐 3:4 POV Crop (3024×4032)",
                    subtitle = "Matches native Oakley/Meta sensor size for Instagram Spin View",
                    checked = autoCrop3by4,
                    onCheckedChange = { autoCrop3by4 = it }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // QuickTime MOV Export Toggle
                SettingToggleRow(
                    title = "🎬 QuickTime .MOV Video Container",
                    subtitle = "Saves videos as .MOV instead of .MP4 with moov.meta keys",
                    checked = exportVideoAsMov,
                    onCheckedChange = { exportVideoAsMov = it }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Optional Burn-In Pill Badge Toggle (off by default)
                SettingToggleRow(
                    title = "🏷️ Burn-in Visual Badge (Optional)",
                    subtitle = "Draws \"${selectedPreset.socialAttribution}\" onto the image (off = native IG detection only)",
                    checked = burnInBadge,
                    onCheckedChange = { burnInBadge = it }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Meta / Instagram App ID (Optional):",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = metaAppId,
                    onValueChange = { metaAppId = it },
                    placeholder = { Text("Optional Facebook/Meta App ID", color = Color.Gray, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MetaBlue,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black)
                        .padding(10.dp)
                ) {
                    Column {
                        Text(
                            text = "EXIF + XMP + QUICKTIME PREVIEW:",
                            color = StatusGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Make: ${selectedPreset.make}\n" +
                                "Model: ${selectedPreset.model}\n" +
                                "Lens: ${selectedPreset.lensModel}\n" +
                                "Code: ${selectedPreset.hardwareCode}\n" +
                                "XMP Tag: ${selectedPreset.socialTag}",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        MetaSettingsStore.save(
                            context = context,
                            preset = selectedPreset,
                            metaAppId = metaAppId,
                            burnInPillBadge = burnInBadge,
                            autoCrop3by4 = autoCrop3by4,
                            exportVideoAsMov = exportVideoAsMov
                        )
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MetaBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Configuration", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = MetaBlue)
        )
    }
}
