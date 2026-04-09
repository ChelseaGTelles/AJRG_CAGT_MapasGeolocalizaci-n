package com.wiz.findmyhouse

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.wiz.findmyhouse.data.MapRepository
import com.wiz.findmyhouse.ui.components.AddressConfigDialog
import com.wiz.findmyhouse.ui.components.AppTopBar
import com.wiz.findmyhouse.ui.components.RouteMap
import com.wiz.findmyhouse.ui.theme.FindMyHouseTheme
import com.wiz.findmyhouse.ui.viewmodel.MapViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import kotlin.coroutines.resume

class MainActivity : ComponentActivity() {
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasLocationPermission = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    private var hasLocationPermission by mutableStateOf(false)
    private lateinit var viewModel: MapViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        Configuration.getInstance().load(applicationContext, getSharedPreferences("osmdroid", MODE_PRIVATE))
        Configuration.getInstance().userAgentValue = packageName

        val repository = MapRepository(OkHttpClient())
        val prefs = getSharedPreferences("find_my_house_prefs", MODE_PRIVATE)
        viewModel = MapViewModel(repository, prefs)

        enableEdgeToEdge()
        requestLocationPermission()

        setContent {
            FindMyHouseTheme {
                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                var showConfigDialog by remember { mutableStateOf(false) }

                LaunchedEffect(hasLocationPermission) {
                    if (hasLocationPermission) {
                        viewModel.currentLocation = getCurrentLocation()
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = { 
                        AppTopBar(
                            homeAddress = if (viewModel.homeAddress.isEmpty()) "Casa no configurada" else viewModel.homeAddress,
                            onConfigClick = { showConfigDialog = true }
                        ) 
                    },
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                        RouteMap(
                            modifier = Modifier.fillMaxSize(),
                            currentLocation = viewModel.currentLocation,
                            homeLocation = viewModel.homeLocation,
                            routePoints = viewModel.routePoints
                        )

                        Card(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth()
                                .align(Alignment.TopCenter),
                            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Mi Ruta a Casa", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (viewModel.homeAddress.isEmpty()) "Destino: No configurado" else "Destino: ${viewModel.homeAddress}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                Button(
                                    onClick = {
                                        if (viewModel.homeLocation == null) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Primero configura la dirección de tu casa.")
                                            }
                                            return@Button
                                        }

                                        if (!hasLocationPermission) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Sin permisos de ubicación.")
                                                requestLocationPermission()
                                            }
                                            return@Button
                                        }
                                        
                                        scope.launch {
                                            viewModel.currentLocation = getCurrentLocation()
                                            if (viewModel.currentLocation == null) {
                                                snackbarHostState.showSnackbar("No se pudo obtener tu ubicación actual.")
                                            } else {
                                                viewModel.calculateRoute()
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !viewModel.isLoading
                                ) {
                                    if (viewModel.isLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text("Trazar mejor ruta")
                                }
                            }
                        }
                    }
                }

                if (showConfigDialog) {
                    AddressConfigDialog(
                        suggestions = viewModel.suggestions,
                        isSearching = viewModel.isSearchingSuggestions,
                        onQueryChanged = { viewModel.onQueryChanged(it) },
                        onDismiss = { showConfigDialog = false },
                        onSelected = { label, point ->
                            viewModel.updateHome(label, point)
                            showConfigDialog = false
                        }
                    )
                }
            }
        }
    }

    private fun requestLocationPermission() {
        permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    private suspend fun getCurrentLocation(): GeoPoint? = withContext(Dispatchers.Main) {
        if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return@withContext null
        suspendCancellableCoroutine { cont ->
            LocationServices.getFusedLocationProviderClient(this@MainActivity)
                .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { cont.resume(it?.let { GeoPoint(it.latitude, it.longitude) }) }
                .addOnFailureListener { cont.resume(null) }
        }
    }
}
