package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.example.ui.SonnetVaultApp
import com.example.ui.VaultViewModel

class MainActivity : FragmentActivity() {

    private val vaultViewModel: VaultViewModel by viewModels {
        VaultViewModel.Factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SonnetVaultApp(viewModel = vaultViewModel)
        }
    }

    override fun onStart() {
        super.onStart()
        vaultViewModel.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        vaultViewModel.onAppBackgrounded()
    }
}
