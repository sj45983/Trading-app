package com.example.ui.card

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyanLiquidity
import com.example.ui.theme.EmeraldBullish
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthdayCardQrStudioSheet(
    config: BirthdayCardConfig,
    sunnyPhotoPath: String?,
    onUpdateConfig: (BirthdayCardConfig) -> Unit,
    onExportSuccessFeedback: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var nameInput by remember(config.recipientName) { mutableStateOf(config.recipientName) }
    var dateInput by remember(config.birthdayDate) { mutableStateOf(config.birthdayDate) }
    var noteInput by remember(config.customNote) { mutableStateOf(config.customNote) }
    var urlInput by remember(config.attachedAppUrl) { mutableStateOf(config.attachedAppUrl) }

    var isExporting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val draftConfig = BirthdayCardConfig(
        recipientName = nameInput,
        birthdayDate = dateInput,
        customNote = noteInput,
        attachedAppUrl = urlInput
    )

    val qrBitmap = remember(draftConfig.effectiveQrPayload) {
        BirthdayCardQrExporter.generateQrBitmap(
            content = draftConfig.effectiveQrPayload,
            sizePx = 512
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GoldContainer)
                        .border(1.dp, GoldPrimary.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Digital Birthday Card & App QR",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Scan, customize, save PNG, or share to Vivo Android",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Live Scannable QR Preview Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurfaceElevated,
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (qrBitmap != null) {
                        Box(
                            modifier = Modifier
                                .size(196.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .border(2.dp, GoldPrimary, RoundedCornerShape(16.dp))
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Scannable App QR Code",
                                modifier = Modifier
                                    .size(176.dp)
                                    .testTag("scannable_app_qr_image")
                            )
                        }
                    }

                    Text(
                        text = "SCAN WITH VIVO / ANDROID CAMERA",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldBullish,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = draftConfig.effectiveQrPayload,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )

                    // One-Tap QR Link Mode Presets
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = urlInput.trim() == DEFAULT_APP_SHARE_URL,
                            onClick = {
                                urlInput = DEFAULT_APP_SHARE_URL
                                onUpdateConfig(draftConfig.copy(attachedAppUrl = DEFAULT_APP_SHARE_URL))
                            },
                            label = { Text("App Link", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = GoldLight,
                                selectedLeadingIconColor = GoldPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("qr_preset_app_link")
                        )

                        FilterChip(
                            selected = urlInput.trim().startsWith("sunnyquant://"),
                            onClick = {
                                val clean = nameInput.trim().ifBlank { "Sunny" }
                                val deepLink = "sunnyquant://gift?to=$clean&vip=SQ1214"
                                urlInput = deepLink
                                onUpdateConfig(draftConfig.copy(attachedAppUrl = deepLink))
                            },
                            label = { Text("App Deep Link", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = GoldLight,
                                selectedLeadingIconColor = GoldPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("qr_preset_deep_link")
                        )
                    }
                }
            }

            // Export & Share Digital Birthday Card Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onUpdateConfig(draftConfig)
                        scope.launch {
                            isExporting = true
                            statusMessage = null
                            val poster = BirthdayCardQrExporter.renderDigitalBirthdayCardPoster(
                                context = context,
                                config = draftConfig,
                                sunnyPhotoPath = sunnyPhotoPath
                            )
                            val result = BirthdayCardQrExporter.saveCardToGallery(
                                context = context,
                                bitmap = poster,
                                recipientName = draftConfig.recipientName
                            )
                            poster.recycle()
                            isExporting = false
                            statusMessage = result.fold(
                                onSuccess = {
                                    onExportSuccessFeedback()
                                    it
                                },
                                onFailure = { "Could not save image: ${it.localizedMessage}" }
                            )
                        }
                    },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = ObsidianVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_card_png_button")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = ObsidianVoid,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Card PNG", fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = {
                        onUpdateConfig(draftConfig)
                        scope.launch {
                            isExporting = true
                            statusMessage = null
                            val poster = BirthdayCardQrExporter.renderDigitalBirthdayCardPoster(
                                context = context,
                                config = draftConfig,
                                sunnyPhotoPath = sunnyPhotoPath
                            )
                            val result = BirthdayCardQrExporter.shareCardImage(
                                context = context,
                                bitmap = poster,
                                config = draftConfig
                            )
                            poster.recycle()
                            isExporting = false
                            if (result.isSuccess) {
                                onExportSuccessFeedback()
                            } else {
                                statusMessage = "Share failed: ${result.exceptionOrNull()?.localizedMessage}"
                            }
                        }
                    },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldBullish.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldBullish),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_card_qr_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Card+QR", fontWeight = FontWeight.Bold)
                }
            }

            if (statusMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldBullish.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, EmeraldBullish.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldBullish,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = statusMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Custom Digital Birthday Card Fields
            Text(
                text = "CUSTOMIZE DIGITAL CARD & ATTACHED QR LINK",
                style = MaterialTheme.typography.labelSmall,
                color = GoldPrimary,
                letterSpacing = 1.2.sp
            )

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoldPrimary,
                unfocusedBorderColor = ObsidianBorder,
                focusedLabelColor = GoldLight,
                unfocusedLabelColor = TextMuted,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = GoldPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        nameInput = it
                        onUpdateConfig(draftConfig.copy(recipientName = it))
                    },
                    label = { Text("Recipient Name") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_name_input")
                )
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = {
                        dateInput = it
                        onUpdateConfig(draftConfig.copy(birthdayDate = it))
                    },
                    label = { Text("Birthday Date") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_date_input")
                )
            }

            OutlinedTextField(
                value = noteInput,
                onValueChange = {
                    noteInput = it
                    onUpdateConfig(draftConfig.copy(customNote = it))
                },
                label = { Text("Birthday Wish Message") },
                minLines = 2,
                maxLines = 4,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_note_input")
            )

            OutlinedTextField(
                value = urlInput,
                onValueChange = {
                    urlInput = it
                    onUpdateConfig(draftConfig.copy(attachedAppUrl = it))
                },
                label = { Text("QR Code Target (App Link or APK Download URL)") },
                placeholder = { Text("Paste Google Drive APK link or app URL") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_qr_url_input")
            )

            // Vivo Android APK Install Quick Guide
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianVoid,
                border = BorderStroke(1.dp, CyanLiquidity.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = CyanLiquidity,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Install on Vivo Android Phone",
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanLiquidity,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "1. In AI Studio Settings/Export menu, choose Build / Download APK.\n" +
                            "2. Send the .apk file to your Vivo phone (or upload to Google Drive & paste its link in the QR field above).\n" +
                            "3. Tap the .apk in Vivo Files app and allow \"Install unknown apps\" to install SunnyQuant 3D.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
