package com.sentinelcap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.sentinelcap.alert.AlertManager
import com.sentinelcap.camera.CameraManager
import com.sentinelcap.location.LocationHelper
import com.sentinelcap.network.ConnectivityManager
import com.sentinelcap.network.ConnectionType
import com.sentinelcap.regional.RegionalThreatLoader
import com.sentinelcap.threat.ThreatClassifier
import com.sentinelcap.threat.ThreatSimulator
import com.sentinelcap.ui.DashboardScreen
import com.sentinelcap.ui.theme.SentinelCapTheme

class MainActivity : ComponentActivity() {

    private lateinit var cameraManager: CameraManager
    private lateinit var threatClassifier: ThreatClassifier
    private lateinit var regionalLoader: RegionalThreatLoader
    private lateinit var locationHelper: LocationHelper
    private lateinit var connectivityManager: ConnectivityManager
    private lateinit var threatSimulator: ThreatSimulator
    private lateinit var alertManager: AlertManager

    private var currentRegion by mutableStateOf("Default")
    private var currentThreats by mutableStateOf(listOf<String>())
    private var connectionType by mutableStateOf(ConnectionType.UNKNOWN)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        cameraManager = CameraManager(this)
        threatClassifier = ThreatClassifier()
        regionalLoader = RegionalThreatLoader(this)
        locationHelper = LocationHelper(this)
        connectivityManager = ConnectivityManager(this)
        alertManager = AlertManager(this)
        threatSimulator = ThreatSimulator(threatClassifier, regionalLoader)

        setContent {
            SentinelCapTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    DashboardScreen(
                        currentRegion = currentRegion,
                        threats = currentThreats,
                        connectionType = connectionType,
                        onStartMonitoring = { cameraManager.startCameraStreams() },
                        onSimulateThreat = { simulateThreat() }
                    )
                }
            }
        }

        loadInitialData()
    }

    private fun loadInitialData() {
        locationHelper.getLastKnownLocation { location ->
            val preset = regionalLoader.loadRegionalPresets(location)
            currentRegion = preset.regionName
            currentThreats = preset.threats
        }
        connectionType = connectivityManager.getConnectionType()
    }

    private fun simulateThreat() {
        val threatEvent = threatSimulator.simulateThreat(currentRegion)
        threatEvent?.let { alertManager.showThreatAlert(it) }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraManager.stopCameraStreams()
        alertManager.shutdown()
    }
}
