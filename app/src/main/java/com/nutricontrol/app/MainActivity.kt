package com.nutricontrol.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.nutricontrol.app.ui.NutriControlTheme

class MainActivity : ComponentActivity() {

    /**
     * Estado reactivo: si el usuario concede el permiso desde Ajustes y vuelve a
     * la app, la pantalla se actualiza sin reiniciar la activity.
     */
    private var cameraGranted by mutableStateOf(false)

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            cameraGranted = granted
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        cameraGranted = hasCameraPermission()
        setContent {
            NutriControlTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    NutriControlApp(cameraPermissionGranted = cameraGranted)
                }
            }
        }

        if (!cameraGranted) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onResume() {
        super.onResume()
        // Cubre el caso de volver de Ajustes después de conceder el permiso.
        val actual = hasCameraPermission()
        if (actual != cameraGranted) cameraGranted = actual
    }

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
}
