package com.example.smartpet

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.example.smartpet.ui.SmartPetApp
import com.example.smartpet.ui.theme.SmartPetTheme

class MainActivity : ComponentActivity() {

    private val viewModel: FeederViewModel by viewModels()

    private val btPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allGranted = grants.isNotEmpty() && grants.values.all { it }
        if (allGranted) {
            viewModel.connectToDevice("ComederoESP32")
        } else {
            Toast.makeText(this, "Se requieren permisos de Bluetooth", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SmartPetTheme(darkTheme = true, dynamicColor = false) {
                SmartPetApp(
                    viewModel = viewModel,
                    onRequestBluetoothConnect = ::requestBtAndConnect
                )
            }
        }
    }

    private fun requestBtAndConnect() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val permissions = arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
            val allGranted = permissions.all { permission ->
                ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
            }
            if (allGranted) {
                viewModel.connectToDevice("ComederoESP32")
            } else {
                btPermissionLauncher.launch(permissions)
            }
        } else {
            viewModel.connectToDevice("ComederoESP32")
        }
    }
}
