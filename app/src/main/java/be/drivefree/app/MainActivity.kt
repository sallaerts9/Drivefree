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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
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
    val database = remember { DriveFreeDatabase.get(context) }
    val trips by database.tripDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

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
    var tripStartedAtMillis by remember { mutableLongStateOf(0L) }
    var previousLocation by remember { mutableStateOf<Location?>(null) }

    fun beginTrip() {
        distanceMeters = 0f
        maxSpeedKmh = 0f
        elapsedSeconds = 0L
        speedKmh = 0f
        previousLocation = null
        startElapsedRealtime = SystemClock.elapsedRealtime()
        tripStartedAtMillis = System.currentTimeMillis()
        recording = true
        permissionMessage = "GPS-ritregistratie actief. Je rit wordt lokaal bewaard wanneer je stopt."
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasLocationPermission =
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasLocationPermission) beginTrip()
        else permissionMessage = "Locatietoestemming geweigerd. Geef DriveFree toegang tot locatie om GPS te gebruiken."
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
                if (provider == null) permissionMessage = "Locatie staat uit. Schakel GPS/locatie in op je telefoon."
                else {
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
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(top = 24.dp, bottom = 32.dp)
            ) {
                item {
                    Text("DriveFree", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("Jouw rit. Jouw gegevens. Gratis.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(24.dp))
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
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = {
                            if (recording) {
                                recording = false
                                speedKmh = 0f
                                val endedAt = System.currentTimeMillis()
                                val duration = ((SystemClock.elapsedRealtime() - startElapsedRealtime) / 1000L).coerceAtLeast(0L)
                                val average = if (duration > 0) distanceMeters / duration * 3.6f else 0f
                                val trip = TripEntity(
                                    startedAtMillis = tripStartedAtMillis,
                                    endedAtMillis = endedAt,
                                    durationSeconds = duration,
                                    distanceMeters = distanceMeters,
                                    averageSpeedKmh = average,
                                    maxSpeedKmh = maxSpeedKmh
                                )
                                scope.launch {
                                    database.tripDao().insert(trip)
                                    permissionMessage = "Rit opgeslagen op je telefoon."
                                }
                            } else if (hasLocationPermission) beginTrip()
                            else permissionLauncher.launch(arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (recording) "Rit stoppen en opslaan" else "Rit starten")
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(permissionMessage, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(28.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Mijn ritten", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${trips.size} ritten", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (trips.isEmpty()) {
                    item {
                        Text("Je opgeslagen ritten verschijnen hier.", modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(trips, key = { it.id }) { trip -> TripHistoryCard(trip) }
                }
                item {
                    Spacer(Modifier.height(12.dp))
                    Text("GPS-registratie werkt voorlopig alleen zolang DriveFree geopend is.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun TripHistoryCard(trip: TripEntity) {
    val date = remember(trip.startedAtMillis) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(trip.startedAtMillis))
    }
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(date, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Metric("AFSTAND", String.format(Locale.getDefault(), "%.2f km", trip.distanceMeters / 1000f))
                Metric("DUUR", formatDuration(trip.durationSeconds))
                Metric("GEM.", String.format(Locale.getDefault(), "%.1f km/u", trip.averageSpeedKmh))
            }
            Spacer(Modifier.height(6.dp))
            Text("Max. ${String.format(Locale.getDefault(), "%.0f km/u", trip.maxSpeedKmh)}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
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
