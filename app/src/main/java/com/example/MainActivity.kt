package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.NcDatabase
import com.example.data.NcRepository
import com.example.ui.NcViewModel
import com.example.ui.screens.CncMainScreen
import com.example.ui.theme.CncSimProTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val dao = NcDatabase.getInstance(applicationContext).ncProgramDao()
        val repository = NcRepository(dao)

        setContent {
            CncSimProTheme {
                val vm: NcViewModel = viewModel(factory = NcViewModel.Factory(repository))
                CncMainScreen(viewModel = vm)
            }
        }
    }
}
