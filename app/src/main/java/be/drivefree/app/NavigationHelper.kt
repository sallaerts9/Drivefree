package be.drivefree.app
import android.content.Context
import android.location.Location
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

data class RouteStep(val instruction: String, val distanceMeters: Double)
data class NavigationRoute(val steps: List<RouteStep>, val polyline: String)
class NavigationHelper(context: Context) {
    private val client = OkHttpClient()
    private var tts: TextToSpeech? = null
    @Volatile private var ttsReady = false
    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) tts?.language = Locale.forLanguageTag("nl-BE")
        }
    }
    suspend fun routeTo(destination: String, origin: Location): NavigationRoute = withContext(Dispatchers.IO) {
        require(destination.isNotBlank()) { "Vul een bestemming in." }
        val encoded = URLEncoder.encode(destination, "UTF-8")
        val geocodeRequest = Request.Builder().url("https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=1")
            .header("User-Agent", "DriveFree/0.4 Android").build()
        val geocodeBody = client.newCall(geocodeRequest).execute().use { it.body?.string() ?: error("Geen antwoord van bestemmingszoeker.") }
        val places = org.json.JSONArray(geocodeBody)
        check(places.length() > 0) { "Bestemming niet gevonden." }
        val place = places.getJSONObject(0)
        val routeUrl = "https://router.project-osrm.org/route/v1/driving/${origin.longitude},${origin.latitude};${place.getDouble("lon")},${place.getDouble("lat")}?overview=full&geometries=geojson&steps=true"
        val routeBody = client.newCall(Request.Builder().url(routeUrl).build()).execute().use { it.body?.string() ?: error("Geen route ontvangen.") }
        val root = JSONObject(routeBody)
        check(root.optString("code") == "Ok") { "Er kon geen autoroute worden berekend." }
        val route = root.getJSONArray("routes").getJSONObject(0)
        val coordinates = route.getJSONObject("geometry").getJSONArray("coordinates")
        val polyline = (0 until coordinates.length()).mapNotNull { i ->
            val pair = coordinates.getJSONArray(i)
            if (pair.length() < 2) null else "${pair.getDouble(1)},${pair.getDouble(0)}"
        }.joinToString(";")
        val legs = route.getJSONArray("legs")
        val result = mutableListOf<RouteStep>()
        for (i in 0 until legs.length()) {
            val steps = legs.getJSONObject(i).getJSONArray("steps")
            for (j in 0 until steps.length()) {
                val step = steps.getJSONObject(j); val maneuver = step.getJSONObject("maneuver")
                val type = maneuver.optString("type", "continue"); val modifier = maneuver.optString("modifier", "")
                val road = step.optString("name", "")
                val phrase = when (type) {
                    "depart" -> "Vertrek"
                    "arrive" -> "Je bent aangekomen"
                    "turn" -> "Sla $modifier"
                    "roundabout", "rotary" -> "Neem de rotonde"
                    "merge" -> "Voeg in"
                    "fork" -> "Houd $modifier aan"
                    "continue" -> "Rijd rechtdoor"
                    else -> "Ga verder"
                }
                result.add(RouteStep(if (road.isBlank()) phrase else "$phrase op $road", step.optDouble("distance", 0.0)))
            }
        }
        NavigationRoute(result, polyline)
    }
    fun speak(text: String) { if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "drivefree-guidance") }
    fun close() { tts?.stop(); tts?.shutdown(); tts = null }
}
