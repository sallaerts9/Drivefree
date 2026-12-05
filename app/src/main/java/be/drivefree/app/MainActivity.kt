package be.drivefree.app
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { DriveFreeApp() } }
}
@Composable
private fun DriveFreeApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val trips by remember { DriveFreeDatabase.get(context).tripDao().observeAll() }.collectAsState(initial = emptyList())
    var hasLocationPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }
    var isRecording by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Locatie wordt alleen gebruikt tijdens een rit die je zelf start.") }
    var destination by remember { mutableStateOf("") }
    var navigationSteps by remember { mutableStateOf<List<RouteStep>>(emptyList()) }
    var navigationPolyline by remember { mutableStateOf("") }
    var stepIndex by remember { mutableIntStateOf(0) }
    var navigationBusy by remember { mutableStateOf(false) }
    var expandedTripId by remember { mutableStateOf<Long?>(null) }
    val navigator = remember { NavigationHelper(context) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        hasLocationPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true || grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasLocationPermission) {
            ContextCompat.startForegroundService(context, Intent(context, TripTrackingService::class.java).setAction(TripTrackingService.ACTION_START))
            isRecording = true; message = "Ritregistratie actief. DriveFree mag op de achtergrond blijven draaien."
        } else message = "Locatietoestemming geweigerd."
    }
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(vertical = 24.dp)) {
                item {
                    Text("DriveFree", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("Jouw rit. Jouw gegevens. Gratis.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(20.dp))
                    Text("RITREGISTRATIE", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Button(onClick = {
                        if (isRecording) {
                            context.startService(Intent(context, TripTrackingService::class.java).setAction(TripTrackingService.ACTION_STOP))
                            isRecording = false; message = "Rit wordt opgeslagen, inclusief routepunten."
                        } else if (hasLocationPermission) {
                            ContextCompat.startForegroundService(context, Intent(context, TripTrackingService::class.java).setAction(TripTrackingService.ACTION_START))
                            isRecording = true; message = "Ritregistratie actief."
                        } else permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.POST_NOTIFICATIONS))
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (isRecording) "Rit stoppen en opslaan" else "Rit starten") }
                    Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(24.dp)); HorizontalDivider(); Spacer(Modifier.height(16.dp))
                    Text("NAVIGATIE", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = destination, onValueChange = { destination = it }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Bestemming") }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go))
                    Button(enabled = destination.isNotBlank() && !navigationBusy, modifier = Modifier.fillMaxWidth(), onClick = {
                        if (!hasLocationPermission) permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        else {
                            navigationBusy = true; message = "Route wordt berekend…"
                            scope.launch {
                                try {
                                    val lm = context.getSystemService(android.content.Context.LOCATION_SERVICE) as LocationManager
                                    @Suppress("MissingPermission")
                                    val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                                        ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                                        ?: error("Nog geen huidige locatie beschikbaar. Open GPS en probeer opnieuw.")
                                    val route = navigator.routeTo(destination, loc)
                                    navigationSteps = route.steps
                                    navigationPolyline = route.polyline
                                    stepIndex = 0
                                    navigationSteps.firstOrNull()?.let { navigator.speak(it.instruction) }
                                    message = "Route klaar: ${navigationSteps.size} aanwijzingen. Kaart staat hieronder."
                                } catch (e: Exception) { message = e.message ?: "Navigatie kon niet worden gestart." }
                                finally { navigationBusy = false }
                            }
                        }
                    }) { Text(if (navigationBusy) "Route zoeken…" else "Bereken route en start stembegeleiding") }
                    if (navigationSteps.isNotEmpty()) {
                        Text("AANWIJZING ${stepIndex + 1} / ${navigationSteps.size}", fontWeight = FontWeight.Bold)
                        Text(navigationSteps[stepIndex].instruction)
                        Text("Afstand van stap: ${navigationSteps[stepIndex].distanceMeters.toInt()} meter")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { navigator.speak(navigationSteps[stepIndex].instruction) }) { Text("Herhaal") }
                            Button(onClick = { if (stepIndex < navigationSteps.lastIndex) stepIndex++; navigator.speak(navigationSteps[stepIndex].instruction) },
                                enabled = stepIndex < navigationSteps.lastIndex) { Text("Volgende") }
                        }
                        if (navigationPolyline.isNotBlank()) {
                            Text("ROUTEKAART", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            TripMap(navigationPolyline, Modifier.fillMaxWidth().height(280.dp))
                        }
                    }
                    Spacer(Modifier.height(24.dp)); HorizontalDivider(); Spacer(Modifier.height(14.dp))
                    Text("MIJN RITTEN", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${trips.size} lokaal opgeslagen ritten", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (trips.isEmpty()) item { Text("Je opgeslagen ritten verschijnen hier.", modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)) }
                else items(trips, key = { it.id }) { trip ->
                    TripCard(trip, expandedTripId == trip.id) { expandedTripId = if (expandedTripId == trip.id) null else trip.id }
                }
            }
        }
    }
    DisposableEffect(navigator) { onDispose { navigator.close() } }
}
@Composable
private fun TripCard(trip: TripEntity, expanded: Boolean, onToggle: () -> Unit) {
    val date = remember(trip.startedAtMillis) { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(trip.startedAtMillis)) }
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(date, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(6.dp))
            Text("Afstand: ${String.format(Locale.getDefault(), "%.2f km", trip.distanceMeters / 1000f)}")
            Text("Duur: ${formatDuration(trip.durationSeconds)}")
            Text("Gemiddeld: ${String.format(Locale.getDefault(), "%.1f km/u", trip.averageSpeedKmh)}")
            Text("Maximum: ${String.format(Locale.getDefault(), "%.0f km/u", trip.maxSpeedKmh)}")
            if (trip.routePoints.isNotBlank()) {
                TextButton(onClick = onToggle) { Text(if (expanded) "Verberg route" else "Bekijk route op kaart") }
                if (expanded) TripMap(trip.routePoints, Modifier.fillMaxWidth().height(240.dp))
            } else Text("Geen routepunten beschikbaar voor deze rit.", style = MaterialTheme.typography.bodySmall)
        }
    }
}
private fun formatDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600; val minutes = (totalSeconds % 3600) / 60; val seconds = totalSeconds % 60
    return if (hours > 0) String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    else String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}
