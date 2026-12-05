package be.drivefree.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
    val trips by remember { DriveFreeDatabase.get(context).tripDao().observeAll() }
        .collectAsState(initial = emptyList())
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isRecording by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Locatie wordt alleen gebruikt tijdens een rit die je zelf start.") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasLocationPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasLocationPermission) {
            ContextCompat.startForegroundService(context, Intent(context, TripTrackingService::class.java).setAction(TripTrackingService.ACTION_START))
            isRecording = true
            message = "Ritregistratie actief. Je kunt DriveFree op de achtergrond laten draaien."
        } else message = "Locatietoestemming geweigerd."
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(vertical = 24.dp)
            ) {
                item {
                    Text("DriveFree", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("Jouw rit. Jouw gegevens. Gratis.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(24.dp))
                    Text("MIJN RITTEN", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${trips.size} opgeslagen ritten", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = {
                            if (isRecording) {
                                context.startService(Intent(context, TripTrackingService::class.java).setAction(TripTrackingService.ACTION_STOP))
                                isRecording = false
                                message = "Rit gestopt en wordt lokaal opgeslagen."
                            } else if (hasLocationPermission) {
                                ContextCompat.startForegroundService(context, Intent(context, TripTrackingService::class.java).setAction(TripTrackingService.ACTION_START))
                                isRecording = true
                                message = "Ritregistratie actief op de achtergrond."
                            } else {
                                permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isRecording) "Rit stoppen en opslaan" else "Rit starten") }
                    Spacer(Modifier.height(10.dp))
                    Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(20.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))
                }
                if (trips.isEmpty()) {
                    item { Text("Je opgeslagen ritten verschijnen hier.", modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)) }
                } else {
                    items(trips, key = { it.id }) { trip -> TripCard(trip) }
                }
            }
        }
    }
}

@Composable
private fun TripCard(trip: TripEntity) {
    val date = remember(trip.startedAtMillis) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(trip.startedAtMillis))
    }
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(date, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text("Afstand: ${String.format(Locale.getDefault(), "%.2f km", trip.distanceMeters / 1000f)}")
            Text("Duur: ${formatDuration(trip.durationSeconds)}")
            Text("Gemiddeld: ${String.format(Locale.getDefault(), "%.1f km/u", trip.averageSpeedKmh)}")
            Text("Maximum: ${String.format(Locale.getDefault(), "%.0f km/u", trip.maxSpeedKmh)}")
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
