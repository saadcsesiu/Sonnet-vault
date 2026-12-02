package com.example

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.VaultDatabase
import com.example.data.preferences.VaultPreferencesRepository
import com.example.data.repository.VaultDocumentRepository
import com.example.security.AesGcmVaultCrypto
import com.example.security.SecretKeyProvider
import com.example.ui.SonnetVaultApp
import com.example.ui.VaultViewModel
import java.io.File
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class TestUiKeyProvider : SecretKeyProvider {
    private val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    override fun getOrCreateKey(): SecretKey = key
    override fun wipeKey() = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class SonnetVaultUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var db: VaultDatabase
    private lateinit var viewModel: VaultViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dataStore = PreferenceDataStoreFactory.create(
            scope = TestScope(UnconfinedTestDispatcher()),
            produceFile = { File(tempFolder.newFolder(), "ui_prefs.preferences_pb") },
        )
        val repository = VaultDocumentRepository(
            dao = db.documentDao(),
            crypto = AesGcmVaultCrypto(TestUiKeyProvider()),
            context = context,
        )
        val prefs = VaultPreferencesRepository(dataStore)
        viewModel = VaultViewModel(repository, prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `full CUJ add search detail reveal copy lock unlock and delete`() {
        composeRule.setContent {
            SonnetVaultApp(viewModel = viewModel, skipSplash = true)
        }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Home screen visible with signature banner
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("home_signature_banner").assertIsDisplayed()

        // Navigate to Documents -> verify empty state
        composeRule.onNodeWithTag("nav_documents").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("empty_vault_state").fetchSemanticsNodes().isNotEmpty()
        }

        // Add a Passport document
        composeRule.onNodeWithTag("documents_add_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("document_edit_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("edit_category_PASSPORT").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_title_input").performTextReplacement("Travel Passport")
        composeRule.onNodeWithTag("document_edit_list")
            .performScrollToNode(hasTestTag("edit_field_Full Name"))
        composeRule.onNodeWithTag("edit_field_Full Name").performTextInput("Sample Holder")
        composeRule.onNodeWithTag("document_edit_list")
            .performScrollToNode(hasTestTag("edit_field_Passport Number"))
        composeRule.onNodeWithTag("edit_field_Passport Number").performTextInput("TEST123456")
        composeRule.onNodeWithTag("edit_save_top_button").performClick()

        // Wait for async Room save + navigation back to Documents
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("documents_screen").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Travel Passport").fetchSemanticsNodes().isNotEmpty()
        }

        // Search by number
        composeRule.onNodeWithTag("documents_search_input").performTextInput("3456")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Travel Passport").assertIsDisplayed()

        // Open details
        composeRule.onNodeWithText("Travel Passport").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("document_detail_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Sensitive number masked by default
        composeRule.onNodeWithTag("field_value_Passport Number").assertIsDisplayed()
        composeRule.onNodeWithText("•••• •••• 3456").assertIsDisplayed()

        // Reveal sensitive number
        composeRule.onNodeWithTag("reveal_button_Passport Number").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("TEST 1234 56").assertIsDisplayed()

        // Copy individual field
        composeRule.onNodeWithTag("copy_button_Passport Number").performClick()
        composeRule.waitForIdle()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("TEST123456", clipboard.primaryClip?.getItemAt(0)?.text?.toString())

        // Navigate back to Documents and clear search, then Settings & About
        composeRule.onNodeWithTag("detail_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("clear_search_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()

        // Switch theme to Dark and check About screen
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("theme_chip_DARK"))
        composeRule.onNodeWithTag("theme_chip_DARK").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_about_row"))
        composeRule.onNodeWithTag("settings_about_row").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Founder: Saad").assertIsDisplayed()
        composeRule.onNodeWithText("Powered by Sonnet Technologies").assertIsDisplayed()
        composeRule.onNodeWithTag("about_back_button").performClick()
        composeRule.waitForIdle()

        // Enable App Lock with PIN 2580
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_app_lock_switch"))
        composeRule.onNodeWithTag("settings_app_lock_switch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("setup_pin_input").performTextInput("2580")
        composeRule.onNodeWithTag("setup_pin_confirm_input").performTextInput("2580")
        composeRule.onNodeWithTag("setup_pin_save_button").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("settings_lock_now_button").fetchSemanticsNodes().isNotEmpty()
        }

        // Lock now and verify LockScreen gates access until 2580 entered
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_lock_now_button"))
        composeRule.onNodeWithTag("settings_lock_now_button").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("lock_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Wrong PIN shows error
        listOf("1", "1", "1", "1").forEach { d ->
            composeRule.onNodeWithTag("pin_key_$d").performClick()
        }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("lock_error_text").fetchSemanticsNodes().isNotEmpty()
        }

        // Correct PIN unlocks cleanly to HomeScreen
        listOf("2", "5", "8", "0").forEach { d ->
            composeRule.onNodeWithTag("pin_key_$d").performClick()
        }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate back to Settings and wipe all data
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("settings_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_about_row"))
        composeRule.onNodeWithTag("settings_delete_all_row").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("confirm_wipe_all_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("confirm_wipe_all_button").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("verify_pin_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("verify_pin_input").performTextInput("2580")
        composeRule.onNodeWithTag("verify_pin_confirm_button").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithTag("lock_screen").fetchSemanticsNodes().isEmpty())
    }
}
