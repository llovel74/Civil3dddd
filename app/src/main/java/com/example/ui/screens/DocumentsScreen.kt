package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DocumentType
import com.example.model.OrderDocument
import com.example.model.SurveyOrder
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LabeledDropdown
import com.example.ui.components.OfficeCard
import com.example.ui.components.SearchField
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.NavyLightContainer
import com.example.ui.theme.NavyPrimary
import com.example.util.toPersianDigits

@Composable
fun DocumentsScreen(
    documents: List<OrderDocument>,
    orders: List<SurveyOrder>,
    onSaveDocument: (OrderDocument) -> Unit,
    onDeleteDocument: (OrderDocument) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }

    val filtered = remember(documents, search) {
        val q = search.trim().lowercase()
        documents.filter {
            q.isEmpty() || it.title.lowercase().contains(q) ||
                it.fileNumber.lowercase().contains(q) ||
                it.clientName.lowercase().contains(q) ||
                it.fileName.lowercase().contains(q)
        }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                SearchField(search, { search = it }, "جستجوی اسناد: شماره پرونده، مشتری، عنوان...")
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.FolderOpen,
                    title = "سندی در آرشیو ثبت نشده است",
                    description = "فایل‌های PDF، نقشه، DWG، مختصات UTM، KMZ/KML و رسیدها را براساس شماره پرونده بایگانی کنید."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { doc ->
                        val type = DocumentType.safeValueOf(doc.docType)
                        OfficeCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (doc.localUri.isNotBlank()) {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(Uri.parse(doc.localUri), "*/*")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(intent)
                                    }
                                }
                            }
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = NavyLightContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Filled.InsertDriveFile, contentDescription = null, tint = NavyPrimary, modifier = Modifier.padding(10.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(doc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("پرونده ${toPersianDigits(doc.fileNumber)}  •  ${doc.clientName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(doc.fileName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(type.label, EmeraldContainer, EmeraldOnContainer)
                                IconButton(onClick = { onDeleteDocument(doc) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف سند", tint = CrimsonError)
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAdd = true },
            containerColor = NavyPrimary,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)
        ) {
            Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Add, contentDescription = "افزودن سند")
                Spacer(modifier = Modifier.width(6.dp))
                Text("افزودن سند", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var docType by remember { mutableStateOf(DocumentType.PDF) }
        var orderId by remember { mutableStateOf("") }
        var fileNumber by remember { mutableStateOf("عمومی") }
        var clientName by remember { mutableStateOf("عمومی") }
        var pickedUri by remember { mutableStateOf("") }
        var pickedName by remember { mutableStateOf("") }
        var pickedSize by remember { mutableStateOf(0L) }
        var notes by remember { mutableStateOf("") }

        val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                pickedUri = uri.toString()
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) pickedName = c.getString(nameIdx) ?: "file"
                        if (sizeIdx >= 0) pickedSize = c.getLong(sizeIdx)
                    }
                }
                if (title.isBlank() && pickedName.isNotBlank()) title = pickedName
            }
        }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("بایگانی سند یا نقشه جدید", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { docPicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (pickedName.isBlank()) "انتخاب فایل از دستگاه (PDF / DWG / UTM / تصویر)" else pickedName)
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان سند *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LabeledDropdown("نوع سند", docType.label, DocumentType.entries.map { it.label }, { i, _ -> docType = DocumentType.entries[i] })
                    if (orders.isNotEmpty()) {
                        val ordOpts = listOf("پرونده عمومی") + orders.map { "${it.fileNumber} - ${it.clientName}" }
                        LabeledDropdown(
                            label = "پرونده مرتبط",
                            selectedText = "$fileNumber - $clientName",
                            options = ordOpts,
                            onSelected = { idx, _ ->
                                if (idx == 0) { orderId = ""; fileNumber = "عمومی"; clientName = "عمومی" }
                                else {
                                    orderId = orders[idx - 1].id
                                    fileNumber = orders[idx - 1].fileNumber
                                    clientName = orders[idx - 1].clientName
                                }
                            }
                        )
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSaveDocument(
                                OrderDocument(
                                    orderId = orderId,
                                    fileNumber = fileNumber,
                                    clientName = clientName,
                                    title = title.trim(),
                                    docType = docType.name,
                                    fileName = pickedName.ifBlank { "${title.trim()}.${docType.extensionHint}" },
                                    localUri = pickedUri,
                                    fileSizeBytes = pickedSize,
                                    notes = notes.trim()
                                )
                            )
                            showAdd = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                ) { Text("ذخیره سند") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("انصراف") } }
        )
    }
}
