package be.drivefree.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DriveFreeApp() }
    }
}

@Composable
private fun DriveFreeApp() {
    val recording = remember { mutableStateOf(false) }
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("DriveFree", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text("Jouw rit. Jouw gegevens. Gratis.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(32.dp))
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
                        Text("--", fontSize = 64.sp, fontWeight = FontWeight.Bold)
                        Text("km/u", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Metric("AFSTAND", "-- km")
                    Metric("DUUR", "--:--")
                    Metric("GEM.", "-- km/u")
                }
                Spacer(Modifier.height(32.dp))
                Button(onClick = { recording.value = !recording.value }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (recording.value) "Rit stoppen" else "Rit starten")
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    if (recording.value) "Registratie-interface actief (GPS volgt in een volgende versie)." else "Nog geen rit bezig",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Text("Voorbeeldscherm • GPS en navigatie nog niet aangesloten", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}
