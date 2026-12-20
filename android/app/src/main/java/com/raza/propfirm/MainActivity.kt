package com.raza.propfirm

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.raza.propfirm.ui.AppRoot
import com.raza.propfirm.ui.theme.RazaColors
import com.raza.propfirm.ui.theme.RazaTheme
import com.raza.propfirm.vm.MainViewModel

class MainActivity : ComponentActivity() {
    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            RazaTheme {
                Surface(Modifier.fillMaxSize(), color = RazaColors.Obsidian) {
                    val vm: MainViewModel = viewModel()
                    AppRoot(vm, startTab = intent.getStringExtra("open"))
                }
            }
        }
    }
}
