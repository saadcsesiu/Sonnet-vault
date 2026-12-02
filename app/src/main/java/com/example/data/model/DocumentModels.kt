package com.example.data.model

import java.util.UUID
import kotlinx.serialization.Serializable

enum class DocumentCategory(
    val displayName: String,
    val shortLabel: String,
    val defaultDocTitle: String,
    val isHomeShortcut: Boolean,
) {
    NATIONAL_ID(
        displayName = "National ID (NID)",
        shortLabel = "NID",
        defaultDocTitle = "National ID Card",
        isHomeShortcut = true,
    ),
    PASSPORT(
        displayName = "Passport",
        shortLabel = "Passport",
        defaultDocTitle = "Passport",
        isHomeShortcut = true,
    ),
    DRIVING_LICENCE(
        displayName = "Driving Licence",
        shortLabel = "Driving Licence",
        defaultDocTitle = "Driving Licence",
        isHomeShortcut = true,
    ),
    BIRTH_CERTIFICATE(
        displayName = "Birth Certificate",
        shortLabel = "Birth Certificate",
        defaultDocTitle = "Birth Certificate",
        isHomeShortcut = true,
    ),
    EDUCATIONAL_CERTIFICATE(
        displayName = "Educational Certificate",
        shortLabel = "Education",
        defaultDocTitle = "Academic Certificate",
        isHomeShortcut = false,
    ),
    TAX_IDENTIFICATION(
        displayName = "Tax Identification",
        shortLabel = "Tax ID",
        defaultDocTitle = "Tax Identification",
        isHomeShortcut = false,
    ),
    OTHER(
        displayName = "Other Documents",
        shortLabel = "Other Documents",
        defaultDocTitle = "Personal Document",
        isHomeShortcut = true,
    );

    companion object {
        fun fromKey(key: String): DocumentCategory {
            return entries.firstOrNull { it.name == key } ?: OTHER
        }

        val homeShortcuts: List<DocumentCategory>
            get() = entries.filter { it.isHomeShortcut }
    }
}

@Serializable
enum class FieldType {
    TEXT,
    NUMBER,
    DATE,
    MULTILINE,
}

@Serializable
data class DocumentField(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val value: String = "",
    val isSensitive: Boolean = false,
    val fieldType: FieldType = FieldType.TEXT,
    val isCustom: Boolean = false,
)

@Serializable
data class EncryptedDocumentPayload(
    val title: String,
    val fields: List<DocumentField>,
)

data class VaultDocument(
    val id: String,
    val category: DocumentCategory,
    val title: String,
    val fields: List<DocumentField>,
    val isPinned: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val lastAccessedAt: Long,
) {
    val nonBlankFields: List<DocumentField>
        get() = fields.filter { it.value.isNotBlank() }

    val holderName: String?
        get() = fields.firstOrNull { field ->
            field.value.isNotBlank() && (
                field.label.contains("Full Name", ignoreCase = true) ||
                    field.label.contains("Taxpayer Name", ignoreCase = true) ||
                    field.label.contains("Holder Name", ignoreCase = true)
                )
        }?.value

    val primarySensitiveField: DocumentField?
        get() = fields.firstOrNull { it.isSensitive && it.value.isNotBlank() }
            ?: fields.firstOrNull {
                it.value.isNotBlank() && (
                    it.label.contains("Number", ignoreCase = true) ||
                        it.label.contains("TIN", ignoreCase = true) ||
                        it.fieldType == FieldType.NUMBER
                    )
            }

    fun matchesQuery(rawQuery: String): Boolean {
        val query = rawQuery.trim()
        if (query.isEmpty()) return true
        if (title.contains(query, ignoreCase = true)) return true
        if (category.displayName.contains(query, ignoreCase = true)) return true
        if (category.shortLabel.contains(query, ignoreCase = true)) return true
        return fields.any { field ->
            field.value.isNotBlank() && (
                field.value.contains(query, ignoreCase = true) ||
                    field.label.contains(query, ignoreCase = true)
                )
        }
    }
}

object DocumentCategoryTemplates {
    fun templateFor(category: DocumentCategory): List<DocumentField> {
        return when (category) {
            DocumentCategory.NATIONAL_ID -> listOf(
                DocumentField(label = "Full Name", fieldType = FieldType.TEXT),
                DocumentField(label = "NID Number", isSensitive = true, fieldType = FieldType.NUMBER),
                DocumentField(label = "Date of Birth", fieldType = FieldType.DATE),
                DocumentField(label = "Father's Name", fieldType = FieldType.TEXT),
                DocumentField(label = "Mother's Name", fieldType = FieldType.TEXT),
                DocumentField(label = "Address", fieldType = FieldType.MULTILINE),
                DocumentField(label = "Additional Notes", fieldType = FieldType.MULTILINE),
            )

            DocumentCategory.PASSPORT -> listOf(
                DocumentField(label = "Full Name", fieldType = FieldType.TEXT),
                DocumentField(label = "Passport Number", isSensitive = true, fieldType = FieldType.NUMBER),
                DocumentField(label = "Date of Birth", fieldType = FieldType.DATE),
                DocumentField(label = "Nationality", fieldType = FieldType.TEXT),
                DocumentField(label = "Issue Date", fieldType = FieldType.DATE),
                DocumentField(label = "Expiry Date", fieldType = FieldType.DATE),
                DocumentField(label = "Issuing Authority", fieldType = FieldType.TEXT),
                DocumentField(label = "Additional Notes", fieldType = FieldType.MULTILINE),
            )

            DocumentCategory.DRIVING_LICENCE -> listOf(
                DocumentField(label = "Full Name", fieldType = FieldType.TEXT),
                DocumentField(label = "Licence Number", isSensitive = true, fieldType = FieldType.NUMBER),
                DocumentField(label = "Date of Birth", fieldType = FieldType.DATE),
                DocumentField(label = "Licence Category", fieldType = FieldType.TEXT),
                DocumentField(label = "Issue Date", fieldType = FieldType.DATE),
                DocumentField(label = "Expiry Date", fieldType = FieldType.DATE),
                DocumentField(label = "Additional Notes", fieldType = FieldType.MULTILINE),
            )

            DocumentCategory.BIRTH_CERTIFICATE -> listOf(
                DocumentField(label = "Full Name", fieldType = FieldType.TEXT),
                DocumentField(label = "Birth Registration Number", isSensitive = true, fieldType = FieldType.NUMBER),
                DocumentField(label = "Date of Birth", fieldType = FieldType.DATE),
                DocumentField(label = "Place of Birth", fieldType = FieldType.TEXT),
                DocumentField(label = "Father's Name", fieldType = FieldType.TEXT),
                DocumentField(label = "Mother's Name", fieldType = FieldType.TEXT),
                DocumentField(label = "Additional Notes", fieldType = FieldType.MULTILINE),
            )

            DocumentCategory.EDUCATIONAL_CERTIFICATE -> listOf(
                DocumentField(label = "Full Name", fieldType = FieldType.TEXT),
                DocumentField(label = "Institution / Board", fieldType = FieldType.TEXT),
                DocumentField(label = "Degree / Qualification", fieldType = FieldType.TEXT),
                DocumentField(label = "Roll / Registration Number", isSensitive = true, fieldType = FieldType.NUMBER),
                DocumentField(label = "Passing Date / Year", fieldType = FieldType.DATE),
                DocumentField(label = "Grade / Result", fieldType = FieldType.TEXT),
                DocumentField(label = "Additional Notes", fieldType = FieldType.MULTILINE),
            )

            DocumentCategory.TAX_IDENTIFICATION -> listOf(
                DocumentField(label = "Taxpayer Name", fieldType = FieldType.TEXT),
                DocumentField(label = "Tax Identification Number (TIN)", isSensitive = true, fieldType = FieldType.NUMBER),
                DocumentField(label = "Tax Zone / Circle", fieldType = FieldType.TEXT),
                DocumentField(label = "Issue Date", fieldType = FieldType.DATE),
                DocumentField(label = "Additional Notes", fieldType = FieldType.MULTILINE),
            )

            DocumentCategory.OTHER -> listOf(
                DocumentField(label = "Holder Name", fieldType = FieldType.TEXT),
                DocumentField(label = "Reference / ID Number", isSensitive = true, fieldType = FieldType.NUMBER),
                DocumentField(label = "Issuing Organization", fieldType = FieldType.TEXT),
                DocumentField(label = "Issue Date", fieldType = FieldType.DATE),
                DocumentField(label = "Expiry Date", fieldType = FieldType.DATE),
                DocumentField(label = "Additional Notes", fieldType = FieldType.MULTILINE),
            )
        }
    }
}
