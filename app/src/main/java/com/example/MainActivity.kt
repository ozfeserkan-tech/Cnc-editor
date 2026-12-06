package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.NcDatabase
import com.example.data.NcRepository
import com.example.ui.NcViewModel
import com.example.ui.UiPreferencesStore
import com.example.ui.screens.CncMainScreen
import com.example.ui.theme.CncSimProTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val dao = NcDatabase.getInstance(applicationContext).ncProgramDao()
        val repository = NcRepository(dao)
        val prefsStore = UiPreferencesStore(applicationContext)

        setContent {
            val vm: NcViewModel = viewModel(factory = NcViewModel.Factory(repository, prefsStore))
            val state by vm.state.collectAsStateWithLifecycle()
            CncSimProTheme(colorTheme = state.uiSettings.colorTheme) {
                CncMainScreen(state = state, viewModel = vm)
            }
        }
    }
}
