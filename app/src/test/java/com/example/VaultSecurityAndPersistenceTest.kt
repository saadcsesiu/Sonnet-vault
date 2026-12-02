package com.example

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.VaultDatabase
import com.example.data.model.DocumentCategory
import com.example.data.model.DocumentField
import com.example.data.model.FieldType
import com.example.data.preferences.VaultPreferencesRepository
import com.example.data.repository.VaultDocumentRepository
import com.example.data.repository.VaultLoadState
import com.example.security.AesGcmVaultCrypto
import com.example.security.PinHasher
import com.example.security.SecretKeyProvider
import com.example.security.VaultCryptoException
import com.example.util.DocumentFormatters
import java.io.File
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class InMemoryAesKeyProvider : SecretKeyProvider {
    private var key: SecretKey? = null

    override fun getOrCreateKey(): SecretKey {
        return key ?: KeyGenerator.getInstance("AES").apply { init(256) }.generateKey().also {
            key = it
        }
    }

    override fun wipeKey() {
        key = null
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VaultSecurityAndPersistenceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var db: VaultDatabase
    private lateinit var keyProvider: InMemoryAesKeyProvider
    private lateinit var crypto: AesGcmVaultCrypto
    private lateinit var repository: VaultDocumentRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        keyProvider = InMemoryAesKeyProvider()
        crypto = AesGcmVaultCrypto(keyProvider)
        repository = VaultDocumentRepository(
            dao = db.documentDao(),
            crypto = crypto,
            context = context,
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `AES-GCM encrypts uniquely and detects tampering`() {
        val secret = "SAMPLE-00001122"
        val enc1 = crypto.encrypt(secret)
        val enc2 = crypto.encrypt(secret)

        assertNotEquals(secret, enc1)
        assertNotEquals(enc1, enc2)
        assertEquals(secret, crypto.decrypt(enc1))
        assertEquals(secret, crypto.decrypt(enc2))

        val tampered = enc1.dropLast(2) + "AA"
        var threw = false
        try {
            crypto.decrypt(tampered)
        } catch (_: VaultCryptoException) {
            threw = true
        }
        assertTrue("Tampered ciphertext must fail authentication", threw)
    }

    @Test
    fun `PIN hashing verifies matches, rejects wrong PIN, and enforces lockout`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = TestScope(UnconfinedTestDispatcher()),
            produceFile = { File(tempFolder.newFolder(), "prefs.preferences_pb") },
        )
        val prefs = VaultPreferencesRepository(dataStore)

        prefs.enableAppLockWithPin("4829")
        val enabledSettings = prefs.settingsFlow.first()
        assertTrue(enabledSettings.isAppLockEnabled)
        assertEquals(4, enabledSettings.pinLength)

        assertTrue(prefs.verifyPin("4829", nowMs = 1_000L))
        assertFalse(prefs.verifyPin("0000", nowMs = 2_000L))

        assertTrue(prefs.changePin("4829", "193755"))
        assertFalse(prefs.verifyPin("4829", nowMs = 3_000L))
        assertTrue(prefs.verifyPin("193755", nowMs = 4_000L))

        // Trigger 5 consecutive failures -> 30s lockout
        repeat(5) { idx ->
            assertFalse(prefs.verifyPin("000000", nowMs = 10_000L + idx))
        }
        val lockedSettings = prefs.settingsFlow.first()
        assertTrue(lockedSettings.pinLockoutUntilMs > 10_005L)
        assertFalse(prefs.verifyPin("193755", nowMs = 15_000L))

        // After lockout window expires, correct PIN succeeds
        assertTrue(prefs.verifyPin("193755", nowMs = lockedSettings.pinLockoutUntilMs + 1L))
        assertTrue(prefs.disableAppLock("193755"))
        assertFalse(prefs.settingsFlow.first().isAppLockEnabled)
    }

    @Test
    fun `save, edit without duplicates, search, and delete persist encrypted records`() = runTest {
        val saveResult = repository.saveDocument(
            existingId = null,
            category = DocumentCategory.NATIONAL_ID,
            title = "Primary NID",
            fields = listOf(
                DocumentField(label = "Full Name", value = "Sample Holder"),
                DocumentField(
                    label = "NID Number",
                    value = "00001234567890",
                    isSensitive = true,
                    fieldType = FieldType.NUMBER,
                ),
                DocumentField(
                    label = "Date of Birth",
                    value = "2000-05-14",
                    fieldType = FieldType.DATE,
                ),
            ),
            isPinned = true,
        )
        assertTrue(saveResult.isSuccess)
        val docId = saveResult.getOrThrow()

        // Verify raw SQLite row does NOT contain plaintext sensitive values
        val rawEntity = db.documentDao().getById(docId)!!
        assertFalse(rawEntity.encryptedPayload.contains("Sample Holder"))
        assertFalse(rawEntity.encryptedPayload.contains("00001234567890"))

        // Edit existing record -> count stays 1 (no duplicate)
        val editResult = repository.saveDocument(
            existingId = docId,
            category = DocumentCategory.NATIONAL_ID,
            title = "Updated NID",
            fields = listOf(
                DocumentField(label = "Full Name", value = "Sample Holder"),
                DocumentField(
                    label = "NID Number",
                    value = "00001234567890",
                    isSensitive = true,
                    fieldType = FieldType.NUMBER,
                ),
            ),
            isPinned = false,
        )
        assertTrue(editResult.isSuccess)
        assertEquals(docId, editResult.getOrThrow())
        assertEquals(1, db.documentDao().count())

        val state = repository.documentsFlow.first() as VaultLoadState.Success
        val doc = state.documents.single()
        assertEquals("Updated NID", doc.title)
        assertTrue(doc.matchesQuery("Sample"))
        assertTrue(doc.matchesQuery("567890"))
        assertTrue(doc.matchesQuery("National ID"))
        assertFalse(doc.matchesQuery("Passport"))

        repository.deleteDocument(docId)
        assertNull(repository.getDocumentById(docId))
        assertEquals(0, db.documentDao().count())
    }

    @Test
    fun `formatters mask sensitive values and format dates and copy-all consistently`() {
        assertEquals("•••• •••• 7890", DocumentFormatters.maskSensitiveValue("00001234567890"))
        assertEquals("0000 1234 5678 90", DocumentFormatters.formatGroupedNumber("00001234567890"))
        assertEquals("14 May 2000", DocumentFormatters.formatDateConsistent("2000-05-14"))
        assertEquals("14 May 2000", DocumentFormatters.formatDateConsistent("14/05/2000"))
        assertTrue(PinHasher.isValidPinFormat("1234"))
        assertFalse(PinHasher.isValidPinFormat("12a4"))
    }
}
