package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DocumentField
import com.example.data.model.FieldType
import com.example.data.model.VaultDocument
import com.example.ui.components.VaultSurfaceCard
import com.example.ui.components.icon
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.VaultMonoTextStyle
import com.example.util.DocumentFormatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailScreen(
    documentId: String,
    documents: List<VaultDocument>,
    onMarkAccessed: (String) -> Unit,
    onTogglePinned: (VaultDocument) -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val document = documents.firstOrNull { it.id == documentId }
    val revealedMap = remember(documentId) { mutableStateMapOf<String, Boolean>() }
    var copiedFieldId by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(documentId) {
        onMarkAccessed(documentId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(document?.category?.shortLabel ?: "Document") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Navigate back",
                        )
                    }
                },
                actions = {
                    if (document != null) {
                        IconButton(
                            onClick = { onTogglePinned(document) },
                            modifier = Modifier.testTag("detail_pin_button"),
                        ) {
                            Icon(
                                imageVector = if (document.isPinned) {
                                    Icons.Rounded.PushPin
                                } else {
                                    Icons.Outlined.PushPin
                                },
                                contentDescription = if (document.isPinned) "Unpin document" else "Pin to Quick Access",
                                tint = if (document.isPinned) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        IconButton(
                            onClick = { onEdit(document.id) },
                            modifier = Modifier.testTag("detail_edit_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit document",
                            )
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("detail_delete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete document",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        if (document == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val nonBlank = document.nonBlankFields
        val primaryFields = nonBlank.filter { !it.isCustom && it.fieldType != FieldType.MULTILINE }
        val secondaryFields = nonBlank.filter { it.isCustom || it.fieldType == FieldType.MULTILINE }
        val hasSensitiveFields = nonBlank.any { it.isSensitive }
        val allRevealed = nonBlank.filter { it.isSensitive }.all { revealedMap[it.id] == true }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("document_detail_screen"),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Header card
                item {
                    VaultSurfaceCard(cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = document.category.icon(),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = document.category.displayName.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = document.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Updated ${DocumentFormatters.formatRelativeTimestamp(document.updatedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (nonBlank.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Button(
                                        onClick = {
                                            val allText = DocumentFormatters.formatCopyAllText(document)
                                            DocumentFormatters.copyToClipboard(
                                                context = context,
                                                label = document.title,
                                                value = allText,
                                                isSensitive = hasSensitiveFields,
                                            )
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Copied all details for ${document.title}")
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("copy_all_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Copy All")
                                    }

                                    if (hasSensitiveFields) {
                                        OutlinedButton(
                                            onClick = {
                                                val target = !allRevealed
                                                nonBlank.filter { it.isSensitive }.forEach { f ->
                                                    revealedMap[f.id] = target
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.testTag("toggle_reveal_all_button"),
                                        ) {
                                            Icon(
                                                imageVector = if (allRevealed) {
                                                    Icons.Rounded.VisibilityOff
                                                } else {
                                                    Icons.Rounded.Visibility
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (allRevealed) "Hide All" else "Reveal All")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (nonBlank.isEmpty()) {
                    item {
                        VaultSurfaceCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "No fields filled in yet",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Tap Edit to add details for this document.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(onClick = { onEdit(document.id) }) {
                                    Text("Edit Document")
                                }
                            }
                        }
                    }
                }

                if (primaryFields.isNotEmpty()) {
                    item {
                        SectionFieldGroup(
                            sectionTitle = "Key Document Information",
                            fields = primaryFields,
                            revealedMap = revealedMap,
                            copiedFieldId = copiedFieldId,
                            onToggleReveal = { fieldId ->
                                revealedMap[fieldId] = !(revealedMap[fieldId] ?: false)
                            },
                            onCopyField = { field ->
                                DocumentFormatters.copyToClipboard(
                                    context = context,
                                    label = field.label,
                                    value = field.value,
                                    isSensitive = field.isSensitive,
                                )
                                copiedFieldId = field.id
                                scope.launch {
                                    snackbarHostState.showSnackbar("Copied ${field.label}")
                                    delay(1600L)
                                    if (copiedFieldId == field.id) {
                                        copiedFieldId = null
                                    }
                                }
                            },
                        )
                    }
                }

                if (secondaryFields.isNotEmpty()) {
                    item {
                        SectionFieldGroup(
                            sectionTitle = "Additional Details & Notes",
                            fields = secondaryFields,
                            revealedMap = revealedMap,
                            copiedFieldId = copiedFieldId,
                            onToggleReveal = { fieldId ->
                                revealedMap[fieldId] = !(revealedMap[fieldId] ?: false)
                            },
                            onCopyField = { field ->
                                DocumentFormatters.copyToClipboard(
                                    context = context,
                                    label = field.label,
                                    value = field.value,
                                    isSensitive = field.isSensitive,
                                )
                                copiedFieldId = field.id
                                scope.launch {
                                    snackbarHostState.showSnackbar("Copied ${field.label}")
                                    delay(1600L)
                                    if (copiedFieldId == field.id) {
                                        copiedFieldId = null
                                    }
                                }
                            },
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Stored locally with AES-256-GCM encryption via Android Keystore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && document != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Document?") },
            text = {
                Text("“${document.title}” will be permanently deleted from your device. This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(document.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("confirm_delete_document_button"),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun SectionFieldGroup(
    sectionTitle: String,
    fields: List<DocumentField>,
    revealedMap: Map<String, Boolean>,
    copiedFieldId: String?,
    onToggleReveal: (String) -> Unit,
    onCopyField: (DocumentField) -> Unit,
) {
    val vaultColors = LocalVaultColors.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = sectionTitle,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        VaultSurfaceCard(cornerRadius = 20.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                fields.forEachIndexed { index, field ->
                    val isRevealed = revealedMap[field.id] == true
                    val displayValue = DocumentFormatters.formatFieldDisplay(
                        value = field.value,
                        fieldType = field.fieldType,
                        isSensitive = field.isSensitive,
                        isRevealed = isRevealed,
                    )
                    val isCopied = copiedFieldId == field.id

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = field.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (field.isSensitive) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Sensitive field",
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }

                            val valueStyle = if (field.fieldType == FieldType.NUMBER || field.isSensitive) {
                                VaultMonoTextStyle
                            } else {
                                MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                            }

                            Text(
                                text = displayValue,
                                style = valueStyle,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("field_value_${field.label}"),
                            )
                        }

                        if (field.isSensitive) {
                            IconButton(
                                onClick = { onToggleReveal(field.id) },
                                modifier = Modifier.testTag("reveal_button_${field.label}"),
                            ) {
                                Icon(
                                    imageVector = if (isRevealed) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = if (isRevealed) {
                                        "Hide ${field.label}"
                                    } else {
                                        "Reveal ${field.label}"
                                    },
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        IconButton(
                            onClick = { onCopyField(field) },
                            modifier = Modifier.testTag("copy_button_${field.label}"),
                        ) {
                            AnimatedContent(targetState = isCopied, label = "copyIconAnim") { copied ->
                                Icon(
                                    imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy ${field.label}",
                                    tint = if (copied) {
                                        vaultColors.verifiedAccent
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                )
                            }
                        }
                    }

                    if (index < fields.lastIndex) {
                        HorizontalDivider(
                            color = vaultColors.hairlineDivider.copy(alpha = 0.65f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }
}
