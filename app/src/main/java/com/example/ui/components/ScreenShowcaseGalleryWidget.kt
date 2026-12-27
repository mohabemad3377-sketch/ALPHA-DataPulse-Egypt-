package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.CryptoTimestampEngine
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PulseCyan
import com.example.ui.theme.SovereignGold

private data class ScreenShowcaseAsset(
    val resId: Int,
    val fileName: String,
    val titleAr: String,
    val titleEn: String,
    val aspect: Float
)

@Composable
fun ScreenShowcaseGalleryWidget(
    language: AppLanguage,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activePreview by remember { mutableStateOf<ScreenShowcaseAsset?>(null) }
    var pendingSaveAsset by remember { mutableStateOf<ScreenShowcaseAsset?>(null) }

    val saveImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        val asset = pendingSaveAsset
        if (uri != null && asset != null) {
            runCatching {
                val outStream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Cannot open image destination stream")
                outStream.use { dest ->
                    context.resources.openRawResource(asset.resId).use { src ->
                        src.copyTo(dest)
                    }
                }
            }.onSuccess {
                onShowMessage(
                    if (language == AppLanguage.AR) "تم حفظ لقطة الشاشة الكاملة بنجاح" else "Full-screen preview saved"
                )
            }.onFailure {
                onShowMessage(
                    if (language == AppLanguage.AR) "تعذر حفظ لقطة الشاشة" else "Failed to save screenshot"
                )
            }
        }
        pendingSaveAsset = null
    }

    val appShot = remember {
        ScreenShowcaseAsset(
            resId = R.drawable.img_screen_app_full,
            fileName = "AlphaDataPulse_App_FullScreen.jpg",
            titleAr = "لقطة التطبيق الكاملة (9:16)",
            titleEn = "Android Full Screen (9:16)",
            aspect = 9f / 16f
        )
    }
    val webShot = remember {
        ScreenShowcaseAsset(
            resId = R.drawable.img_screen_web_full,
            fileName = "AlphaDataPulse_WebPortal_FullPage.jpg",
            titleAr = "لقطة بوابة الويب الكاملة (16:9)",
            titleEn = "Web Portal Full Page (16:9)",
            aspect = 16f / 9f
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("screen_showcase_gallery"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, AlphaTheme.colors.goldAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.PhotoLibrary,
                    contentDescription = null,
                    tint = AlphaTheme.colors.goldAccent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (language == AppLanguage.AR) "معرض لقطات الشاشة الكاملة للتطبيق والويب" else "Full-Screen App & Web Portal Screenshots",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (language == AppLanguage.AR) {
                            "اضغط على أي لقطة لعرضها بملء الشاشة أو حفظها بصيغة HD"
                        } else {
                            "Tap any preview for full-screen inspection or HD export"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                // App Full-Screen Portrait Preview
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF040A16),
                    border = BorderStroke(1.dp, PulseCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(0.95f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { activePreview = appShot }
                        .testTag("preview_app_screenshot")
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Image(
                            painter = painterResource(id = appShot.resId),
                            contentDescription = appShot.titleEn,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.62f)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = PulseCyan, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (language == AppLanguage.AR) appShot.titleAr else appShot.titleEn,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = IceWhite
                            )
                        }
                    }
                }

                // Web Portal Full-Page Landscape Preview
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF040A16),
                    border = BorderStroke(1.dp, SovereignGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1.25f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { activePreview = webShot }
                        .testTag("preview_web_screenshot")
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Image(
                            painter = painterResource(id = webShot.resId),
                            contentDescription = webShot.titleEn,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Web, contentDescription = null, tint = SovereignGold, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (language == AppLanguage.AR) webShot.titleAr else webShot.titleEn,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = IceWhite
                            )
                        }
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "يشمل خريطة Anycast ومخطط 60 ثانية والطرفية وتوثيق SHA-256"
                            } else {
                                "Includes Anycast map, 60s line chart, ping terminal & SHA-256 proof"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }
        }
    }

    val inspecting = activePreview
    if (inspecting != null) {
        Dialog(
            onDismissRequest = { activePreview = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF040811))
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Fullscreen, contentDescription = null, tint = SovereignGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (language == AppLanguage.AR) inspecting.titleAr else inspecting.titleEn,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                        IconButton(
                            onClick = { activePreview = null },
                            modifier = Modifier.testTag("close_screenshot_dialog")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Image(
                        painter = painterResource(id = inspecting.resId),
                        contentDescription = inspecting.titleEn,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    )

                    Button(
                        onClick = {
                            pendingSaveAsset = inspecting
                            saveImageLauncher.launch(
                                CryptoTimestampEngine.sanitizeDownloadFilename(inspecting.fileName, "AlphaDataPulse_Preview.jpg")
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("download_screenshot_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SovereignGold,
                            contentColor = Color(0xFF261A00)
                        )
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (language == AppLanguage.AR) "حفظ لقطة الشاشة بجودة كاملة" else "Save Full-Resolution Screenshot")
                    }
                }
            }
        }
    }
}
