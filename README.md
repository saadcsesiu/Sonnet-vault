# Sonnet Vault

**Sonnet Vault** is an offline-first, privacy-focused personal digital document organizer for Android, developed by **Sonnet Technologies**.

People frequently need quick access to details from essential identity documents—such as a National ID, Passport, Driving Licence, or Birth Certificate—when physical copies are not on hand. Sonnet Vault keeps that information organized, easy to read, and encrypted locally on your device.

---

## Main Features

- **Organized Document Vault:** Predefined templates for **National ID (NID)**, **Passport**, **Driving Licence**, **Birth Certificate**, **Educational Certificate**, **Tax Identification**, and **Other Documents**, plus unlimited custom fields.
- **Smart Home Dashboard:** Personalized greeting, quick-access pinned documents, recently accessed records, category status shortcuts, and a lifecycle-aware animated Sonnet Vault signature emblem.
- **Readable & Secure Details:** Sensitive document numbers are masked by default with per-field or reveal-all controls, consistent date formatting, grouped number spacing, one-tap field copy, and Copy All.
- **Offline Instant Search:** Filter locally by category or search across document titles, categories, holder names, document numbers, and notes—without sending queries anywhere.
- **App Lock Protection:** Optional 4- or 6-digit PIN lock, biometric authentication support (fingerprint/face via AndroidX Biometric), configurable auto-lock timeouts, and brute-force attempt throttling.
- **Light & Dark Themes:** Material 3 interface tailored to the Sonnet Technologies burgundy-and-cream identity with full adaptive layout support.
- **Full Data Control:** Inspect local encrypted storage usage and permanently erase all application data and keys at any time.

---

## Technology Stack

- **Language:** Kotlin
- **UI Framework:** Jetpack Compose & Material Design 3
- **Architecture:** MVVM with StateFlow, Repository pattern, and type-safe Navigation Compose
- **Local Persistence:** Room (SQLite) & Jetpack DataStore Preferences
- **Security & Cryptography:** Android Keystore (`AES/GCM/NoPadding`, 256-bit keys), PBKDF2 salted PIN hashing, AndroidX `BiometricPrompt`
- **Serialization & Testing:** `kotlinx.serialization`, JUnit 4, Kotlin Coroutines Test, Robolectric, Compose UI Test

---

## Privacy & Security Overview

Sonnet Vault is built around strict local privacy:

- **100% Offline Core:** No user accounts, no cloud database, no analytics, no advertising SDKs, and no `INTERNET` permission.
- **Encrypted Storage:** Document titles and field payloads are encrypted on-device with **AES-256-GCM** using hardware-backed keys in the **Android Keystore** before being written to Room.
- **Hashed PINs:** App lock PINs are never stored in plaintext; only salted **PBKDF2** hashes are persisted and verified in constant time.
- **Backup Exclusion:** `android:allowBackup="false"` and backup exclusion rules prevent encrypted vault files from being uploaded to cloud backups.
- **Clipboard Hygiene:** Copied sensitive fields are flagged with `ClipDescription.EXTRA_IS_SENSITIVE` on Android 13+.

> **Important Security Notice:** No software system can guarantee absolute immunity against physical device compromise or OS-level threats. Always secure your device with a strong screen lock and keep independent offline backups of your original documents.

---

## Local Setup & Building

1. Clone the repository.
2. Copy `local.properties.example` to `local.properties` and set `sdk.dir` if needed (Android Studio sets this automatically).
3. Build and run unit/Robolectric tests:

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

For release builds, supply signing credentials strictly via environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`)—never commit keystores or passwords to Git.

---

## Developer

- **Organization:** Sonnet Technologies
- **Founder:** Saad (`Founder | Sonnet`)
- **GitHub:** [https://github.com/saadcsesiu](https://github.com/saadcsesiu)
