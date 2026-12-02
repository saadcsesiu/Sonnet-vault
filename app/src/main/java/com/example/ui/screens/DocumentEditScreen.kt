package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DocumentCategory
import com.example.data.model.DocumentCategoryTemplates
import com.example.data.model.DocumentField
import com.example.data.model.FieldType
import com.example.data.model.VaultDocument
import com.example.ui.components.VaultSurfaceCard
import com.example.util.DocumentFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentEditScreen(
    existingDocument: VaultDocument?,
    initialCategory: DocumentCategory,
    isSaving: Boolean,
    onSave: (
        existingId: String?,
        category: DocumentCategory,
        title: String,
        fields: List<DocumentField>,
        isPinned: Boolean,
        existingCreatedAt: Long?,
    ) -> Unit,
    onBack: () -> Unit,
) {
    val isEditing = existingDocument != null

    var category by remember(existingDocument?.id) {
        mutableStateOf(existingDocument?.category ?: initialCategory)
    }
    var title by remember(existingDocument?.id) {
        mutableStateOf(existingDocument?.title ?: initialCategory.defaultDocTitle)
    }
    var isPinned by remember(existingDocument?.id) {
        mutableStateOf(existingDocument?.isPinned ?: false)
    }
    val fields = remember(existingDocument?.id) {
        mutableStateListOf<DocumentField>().apply {
            val initial = existingDocument?.fields?.takeIf { it.isNotEmpty() }
                ?: DocumentCategoryTemplates.templateFor(initialCategory)
            addAll(initial)
        }
    }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showCustomFieldDialog by remember { mutableStateOf(false) }
    var activeDateFieldId by remember { mutableStateOf<String?>(null) }
    var hasUserEdited by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(existingDocument?.id) {
        if (existingDocument != null) {
            category = existingDocument.category
            title = existingDocument.title
            isPinned = existingDocument.isPinned
            fields.clear()
            fields.addAll(
                existingDocument.fields.ifEmpty {
                    DocumentCategoryTemplates.templateFor(existingDocument.category)
                },
            )
            hasUserEdited = false
        }
    }

    fun handleBack() {
        if (hasUserEdited && !isSaving) {
            showDiscardConfirm = true
        } else {
            onBack()
        }
    }

    BackHandler(enabled = hasUserEdited && !isSaving) {
        showDiscardConfirm = true
    }

    fun switchCategory(newCategory: DocumentCategory) {
        if (newCategory == category) return
        val previousDefaultTitle = category.defaultDocTitle
        if (title.isBlank() || title == previousDefaultTitle) {
            title = newCategory.defaultDocTitle
        }
        val existingByLabel = fields.associateBy { it.label.lowercase() }
        val customFields = fields.filter { it.isCustom }
        val newTemplate = DocumentCategoryTemplates.templateFor(newCategory).map { tpl ->
            val match = existingByLabel[tpl.label.lowercase()]
            if (match != null && match.value.isNotBlank()) {
                tpl.copy(value = match.value, isSensitive = match.isSensitive)
            } else {
                tpl
            }
        }
        fields.clear()
        fields.addAll(newTemplate)
        fields.addAll(customFields)
        category = newCategory
        hasUserEdited = true
    }

    fun validateAndSave() {
        val trimmedTitle = title.trim()
        val hasAnyFieldValue = fields.any { it.value.isNotBlank() }
        if (trimmedTitle.isEmpty()) {
            validationError = "Please enter a document title."
            return
        }
        if (!hasAnyFieldValue) {
            validationError = "Enter at least one detail field before saving."
            return
        }
        validationError = null
        onSave(
            existingDocument?.id,
            category,
            trimmedTitle,
            fields.toList(),
            isPinned,
            existingDocument?.createdAt,
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Document" else "Add Document") },
                navigationIcon = {
                    IconButton(
                        onClick = ::handleBack,
                        modifier = Modifier.testTag("edit_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Navigate back",
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = ::validateAndSave,
                        enabled = !isSaving,
                        modifier = Modifier.testTag("edit_save_top_button"),
                    ) {
                        Text(if (isSaving) "Saving…" else "Save")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("document_edit_screen"),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxSize()
                    .testTag("document_edit_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Category picker
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Category",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DocumentCategory.entries, key = { it.name }) { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { switchCategory(cat) },
                                    label = { Text(cat.shortLabel) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier.testTag("edit_category_${cat.name}"),
                                )
                            }
                        }
                    }
                }

                // Title & Quick Access Pin
                item {
                    VaultSurfaceCard(cornerRadius = 20.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = {
                                    title = it
                                    hasUserEdited = true
                                    validationError = null
                                },
                                label = { Text("Document Title *") },
                                placeholder = { Text("e.g., Personal Passport") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_title_input"),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pin to Quick Access",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "Show on Home screen for instant access",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = isPinned,
                                    onCheckedChange = {
                                        isPinned = it
                                        hasUserEdited = true
                                    },
                                )
                            }
                        }
                    }
                }

                // Validation error banner
                if (validationError != null) {
                    item {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .testTag("edit_validation_error"),
                        )
                    }
                }

                // Dynamic fields
                item {
                    Text(
                        text = "Document Details (Optional fields can be left blank)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                items(fields.size) { index ->
                    val field = fields[index]
                    DocumentFieldEditorCard(
                        field = field,
                        onValueChange = { newValue ->
                            fields[index] = field.copy(value = newValue)
                            hasUserEdited = true
                            validationError = null
                        },
                        onToggleSensitive = {
                            fields[index] = field.copy(isSensitive = !field.isSensitive)
                            hasUserEdited = true
                        },
                        onOpenDatePicker = if (field.fieldType == FieldType.DATE) {
                            { activeDateFieldId = field.id }
                        } else {
                            null
                        },
                        onRemove = if (field.isCustom) {
                            {
                                fields.removeAt(index)
                                hasUserEdited = true
                            }
                        } else {
                            null
                        },
                    )
                }

                // Add custom field
                item {
                    OutlinedButton(
                        onClick = { showCustomFieldDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_custom_field_button"),
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Custom Field")
                    }
                }

                // Primary Save CTA
                item {
                    Button(
                        onClick = ::validateAndSave,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_save_button"),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(if (isEditing) "Save Changes" else "Save to Vault")
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showCustomFieldDialog) {
        AddCustomFieldDialog(
            onDismiss = { showCustomFieldDialog = false },
            onAdd = { label, type, sensitive ->
                fields.add(
                    DocumentField(
                        label = label,
                        value = "",
                        isSensitive = sensitive,
                        fieldType = type,
                        isCustom = true,
                    ),
                )
                hasUserEdited = true
                showCustomFieldDialog = false
            },
        )
    }

    if (activeDateFieldId != null) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { activeDateFieldId = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        val targetId = activeDateFieldId
                        if (millis != null && targetId != null) {
                            val idx = fields.indexOfFirst { it.id == targetId }
                            if (idx >= 0) {
                                fields[idx] = fields[idx].copy(
                                    value = DocumentFormatters.formatDateFromMillis(millis),
                                )
                                hasUserEdited = true
                            }
                        }
                        activeDateFieldId = null
                    },
                ) {
                    Text("Set Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDateFieldId = null }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Discard unsaved changes?") },
            text = { Text("Any changes you made to this document will not be saved.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        onBack()
                    },
                ) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("Keep Editing")
                }
            },
        )
    }
}

@Composable
private fun DocumentFieldEditorCard(
    field: DocumentField,
    onValueChange: (String) -> Unit,
    onToggleSensitive: () -> Unit,
    onOpenDatePicker: (() -> Unit)?,
    onRemove: (() -> Unit)?,
) {
    VaultSurfaceCard(cornerRadius = 18.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = field.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = field.isSensitive,
                        onClick = onToggleSensitive,
                        label = {
                            Text(
                                text = if (field.isSensitive) "Masked" else "Visible",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (field.isSensitive) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                        },
                    )
                    if (onRemove != null) {
                        IconButton(onClick = onRemove) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove ${field.label}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = field.value,
                onValueChange = onValueChange,
                placeholder = {
                    val hint = when (field.fieldType) {
                        FieldType.DATE -> "YYYY-MM-DD or tap calendar"
                        FieldType.NUMBER -> "Enter ${field.label.lowercase()}"
                        else -> "Enter ${field.label.lowercase()}"
                    }
                    Text(hint)
                },
                singleLine = field.fieldType != FieldType.MULTILINE,
                minLines = if (field.fieldType == FieldType.MULTILINE) 2 else 1,
                maxLines = if (field.fieldType == FieldType.MULTILINE) 5 else 1,
                trailingIcon = if (onOpenDatePicker != null) {
                    {
                        IconButton(onClick = onOpenDatePicker) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = "Pick date",
                            )
                        }
                    }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = if (field.fieldType == FieldType.TEXT || field.fieldType == FieldType.MULTILINE) {
                        KeyboardCapitalization.Sentences
                    } else {
                        KeyboardCapitalization.None
                    },
                    keyboardType = when (field.fieldType) {
                        FieldType.NUMBER -> KeyboardType.Text
                        else -> KeyboardType.Text
                    },
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_field_${field.label}"),
            )
        }
    }
}

@Composable
private fun AddCustomFieldDialog(
    onDismiss: () -> Unit,
    onAdd: (label: String, type: FieldType, sensitive: Boolean) -> Unit,
) {
    var label by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(FieldType.TEXT) }
    var sensitive by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Field") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = {
                        label = it
                        error = null
                    },
                    label = { Text("Field Name") },
                    placeholder = { Text("e.g., Blood Group, Emergency Contact") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_field_label_input"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Field Format", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            FieldType.TEXT to "Text",
                            FieldType.NUMBER to "ID / No.",
                            FieldType.DATE to "Date",
                        ).forEach { (type, title) ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = type },
                                label = { Text(title) },
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Mask value by default", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = sensitive, onCheckedChange = { sensitive = it })
                }
                if (error != null) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = label.trim()
                    if (trimmed.isEmpty()) {
                        error = "Please enter a field name."
                    } else {
                        onAdd(trimmed, selectedType, sensitive)
                    }
                },
                modifier = Modifier.testTag("custom_field_confirm_button"),
            ) {
                Text("Add Field")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
