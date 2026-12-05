package be.drivefree.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DriveFreeApp() }
    }
}

@Composable
private fun DriveFreeApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var recording by remember { mutableStateOf(false) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionMessage by remember { mutableStateOf("GPS wordt pas gebruikt wanneer je een rit start.") }
    var speedKmh by remember { mutableStateOf(0f) }
    var distanceMeters by remember { mutableStateOf(0f) }
    var maxSpeedKmh by remember { mutableStateOf(0f) }
    var elapsedSeconds by remember { mutableStateOf(0L) }
    var startElapsedRealtime by remember { mutableLongStateOf(0L) }
    var previousLocation by remember { mutableStateOf<Location?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasLocationPermission =
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasLocationPermission) {
            distanceMeters = 0f
            maxSpeedKmh = 0f
            elapsedSeconds = 0L
            speedKmh = 0f
            previousLocation = null
            startElapsedRealtime = SystemClock.elapsedRealtime()
            recording = true
            permissionMessage = "GPS-ritregistratie actief."
        } else {
            permissionMessage = "Locatietoestemming geweigerd. Geef DriveFree toegang tot locatie om GPS te gebruiken."
        }
    }

    DisposableEffect(recording, hasLocationPermission) {
        if (!recording || !hasLocationPermission) {
            onDispose { }
        } else {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (location.hasAccuracy() && location.accuracy > 50f) return
                    val previous = previousLocation
                    if (previous != null) {
                        val segment = previous.distanceTo(location)
                        if (segment in 0f..500f) distanceMeters += segment
                    }
                    previousLocation = location
                    val currentSpeed = if (location.hasSpeed()) location.speed * 3.6f else 0f
                    speedKmh = currentSpeed
                    if (currentSpeed > maxSpeedKmh) maxSpeedKmh = currentSpeed
                }
            }
            try {
                val provider = when {
                    locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                    locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                    else -> null
                }
                if (provider == null) {
                    permissionMessage = "Locatie staat uit. Schakel GPS/locatie in op je telefoon."
                } else {
                    locationManager.requestLocationUpdates(provider, 1000L, 0f, listener, Looper.getMainLooper())
                    permissionMessage = "Wachten op GPS-signaal…"
                }
            } catch (_: SecurityException) {
                permissionMessage = "Geen locatietoegang. Controleer de Android-appmachtigingen."
            } catch (_: IllegalArgumentException) {
                permissionMessage = "Geen geschikte locatieprovider beschikbaar."
            }
            onDispose {
                try { locationManager.removeUpdates(listener) } catch (_: SecurityException) { }
            }
        }
    }

    LaunchedEffect(recording) {
        while (recording) {
            elapsedSeconds = ((SystemClock.elapsedRealtime() - startElapsedRealtime) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    val averageSpeed = if (elapsedSeconds > 0) distanceMeters / elapsedSeconds * 3.6f else 0f
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("DriveFree", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text("Jouw rit. Jouw gegevens. Gratis.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(28.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("HUIDIGE SNELHEID", style = MaterialTheme.typography.labelLarge)
                        Text(if (recording) String.format(Locale.getDefault(), "%.0f", speedKmh) else "--", fontSize = 64.sp, fontWeight = FontWeight.Bold)
                        Text("km/u", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Metric("AFSTAND", String.format(Locale.getDefault(), "%.2f km", distanceMeters / 1000f))
                    Metric("DUUR", formatDuration(elapsedSeconds))
                    Metric("GEM.", String.format(Locale.getDefault(), "%.1f km/u", averageSpeed))
                }
                Spacer(Modifier.height(12.dp))
                Metric("MAXIMUMSNELHEID", String.format(Locale.getDefault(), "%.0f km/u", maxSpeedKmh))
                Spacer(Modifier.height(28.dp))
                Button(
                    onClick = {
                        if (recording) {
                            recording = false
                            speedKmh = 0f
                            permissionMessage = "Rit gestopt. De rit wordt in een volgende stap lokaal opgeslagen."
                        } else if (hasLocationPermission) {
                            distanceMeters = 0f
                            maxSpeedKmh = 0f
                            elapsedSeconds = 0L
                            previousLocation = null
                            startElapsedRealtime = SystemClock.elapsedRealtime()
                            recording = true
                        } else {
                            permissionLauncher.launch(arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (recording) "Rit stoppen" else "Rit starten")
                }
                Spacer(Modifier.height(14.dp))
                Text(permissionMessage, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.weight(1f))
                Text("GPS werkt terwijl DriveFree geopend is. Achtergrondregistratie volgt later.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun formatDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    else String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}

@Composable
private fun Metric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}
