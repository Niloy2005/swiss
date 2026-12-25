package app.swiss.feature.qr.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.InkTextField
import app.swiss.core.designsystem.components.SectionHeader
import app.swiss.core.designsystem.components.SegmentedToggle
import app.swiss.core.designsystem.components.SwipeToDeleteRow
import app.swiss.feature.qr.data.QrRepository
import app.swiss.feature.qr.domain.QrMatrixEncoder
import app.swiss.feature.qr.domain.QrPayloads
import app.swiss.feature.qr.domain.QrType
import app.swiss.feature.qr.domain.WifiSecurity
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.time.Clock

@Composable
fun QrScreen(
    repository: QrRepository,
    clock: Clock,
    initialPayload: String? = null,
    onBack: () -> Unit,
) {
    val history by repository.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = SwissTheme.colors

    val startsWithUrl = initialPayload?.startsWith("http://", ignoreCase = true) == true ||
        initialPayload?.startsWith("https://", ignoreCase = true) == true
    var tab by remember { mutableStateOf(if (startsWithUrl) QrType.URL else QrType.TEXT) }
    var textInput by remember { mutableStateOf(if (!startsWithUrl) initialPayload.orEmpty() else "") }
    var urlInput by remember { mutableStateOf(if (startsWithUrl) initialPayload.orEmpty() else "") }
    var upiVpa by remember { mutableStateOf("") }
    var upiName by remember { mutableStateOf("") }
    var upiAmount by remember { mutableStateOf("") }
    var upiNote by remember { mutableStateOf("") }
    var wifiSsid by remember { mutableStateOf("") }
    var wifiPass by remember { mutableStateOf("") }
    var wifiSec by remember { mutableStateOf(WifiSecurity.WPA) }

    val payload: String = remember(tab, textInput, urlInput, upiVpa, upiName, upiAmount, upiNote, wifiSsid, wifiPass, wifiSec) {
        when (tab) {
            QrType.TEXT -> textInput.trim()
            QrType.URL -> QrPayloads.url(urlInput)
            QrType.UPI -> if (QrPayloads.isValidVpa(upiVpa)) {
                QrPayloads.upi(upiVpa, upiName, upiAmount, upiNote)
            } else ""
            QrType.WIFI -> if (wifiSsid.isNotBlank()) {
                QrPayloads.wifi(wifiSsid, wifiPass, wifiSec)
            } else ""
        }
    }

    val matrix = remember(payload) { QrMatrixEncoder.encode(payload, size = 1) }

    InkScaffold(
        title = "QR Generator",
        onBack = onBack,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "tabs") {
                    SegmentedToggle(
                        options = QrType.entries,
                        selected = tab,
                        labelOf = { it.label },
                        onSelect = { tab = it },
                    )
                }

                item(key = "inputs") {
                    InkCard(modifier = Modifier.fillMaxWidth()) {
                        when (tab) {
                            QrType.TEXT -> InkTextField(textInput, { textInput = it }, "Text", placeholder = "Any text", singleLine = false)
                            QrType.URL -> InkTextField(urlInput, { urlInput = it }, "URL", placeholder = "example.com")
                            QrType.UPI -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                InkTextField(upiVpa, { upiVpa = it }, "UPI ID (VPA)", placeholder = "name@bank")
                                InkTextField(upiName, { upiName = it }, "Payee name", placeholder = "Optional")
                                InkTextField(
                                    upiAmount,
                                    { upiAmount = it },
                                    "Amount (INR)",
                                    placeholder = "Optional",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                )
                                InkTextField(upiNote, { upiNote = it }, "Note", placeholder = "Optional")
                            }
                            QrType.WIFI -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                InkTextField(wifiSsid, { wifiSsid = it }, "Network SSID", placeholder = "Wi-Fi name")
                                SegmentedToggle(WifiSecurity.entries, wifiSec, { it.label }, { wifiSec = it })
                                if (wifiSec != WifiSecurity.NONE) {
                                    InkTextField(wifiPass, { wifiPass = it }, "Password", placeholder = "Wi-Fi password")
                                }
                            }
                        }
                    }
                }

                if (matrix != null) {
                    item(key = "preview") {
                        InkCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                // Always dark modules on light paper for scanner reliability
                                Box(
                                    modifier = Modifier
                                        .size(216.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White)
                                        .padding(12.dp),
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val w = matrix.width
                                        val h = matrix.height
                                        val cellW = size.width / w.toFloat()
                                        val cellH = size.height / h.toFloat()
                                        for (y in 0 until h) {
                                            for (x in 0 until w) {
                                                if (matrix.get(x, y)) {
                                                    drawRect(
                                                        color = Color.Black,
                                                        topLeft = Offset(x * cellW, y * cellH),
                                                        size = Size(cellW + 0.5f, cellH + 0.5f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    InkButton(
                                        text = "Share PNG",
                                        onClick = { shareQrPng(context, payload) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    InkButton(
                                        text = "Copy",
                                        style = InkButtonStyle.OUTLINE,
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("QR", payload))
                                            scope.launch { snackbarHostState.showSnackbar("Payload copied") }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    InkButton(
                                        text = "Save",
                                        style = InkButtonStyle.OUTLINE,
                                        onClick = {
                                            scope.launch {
                                                repository.save(tab, payload, null, clock.millis())
                                                snackbarHostState.showSnackbar("Saved to history")
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                if (history.isNotEmpty()) {
                    item(key = "history_hdr") { SectionHeader(title = "History") }
                    items(history, key = { it.id }) { item ->
                        SwipeToDeleteRow(onDelete = { scope.launch { repository.delete(item.id) } }) {
                            InkCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    tab = QrType.TEXT
                                    textInput = item.payload
                                },
                            ) {
                                Text(
                                    text = item.label ?: item.payload,
                                    style = SwissTheme.typography.body,
                                    color = colors.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = QrType.fromCode(item.typeCode).label,
                                    style = SwissTheme.typography.bodySmall,
                                    color = colors.inkMuted,
                                )
                            }
                        }
                    }
                }
            }
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

private fun shareQrPng(context: Context, payload: String) {
    val bmp = QrMatrixEncoder.toBitmap(payload, 1024) ?: return
    val dir = File(context.cacheDir, "qr").apply { mkdirs() }
    val file = File(dir, "swiss-qr.png")
    FileOutputStream(file).use { out ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share QR code"))
}
