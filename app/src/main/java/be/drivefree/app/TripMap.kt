package be.drivefree.app
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun TripMap(routePoints: String, modifier: Modifier = Modifier) {
    AndroidView(modifier = modifier, factory = { context ->
        WebView(context).apply { settings.javaScriptEnabled = true; webViewClient = WebViewClient() }
    }, update = { view ->
        val coords = routePoints.split(";").mapNotNull { item ->
            val p = item.split(",")
            if (p.size != 2) null else {
                val lat = p[0].toDoubleOrNull(); val lon = p[1].toDoubleOrNull()
                if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) "[$lat,$lon]" else null
            }
        }.joinToString(",")
        val html = """
            <!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1">
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
            <style>html,body,#map{height:100%;margin:0;background:#17202a}</style></head>
            <body><div id="map"></div><script>
            const pts=[$coords];const map=L.map('map');
            L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'&copy; OpenStreetMap'}).addTo(map);
            if(pts.length){const line=L.polyline(pts,{color:'#24a8ff',weight:5}).addTo(map);map.fitBounds(line.getBounds(),{padding:[18,18]});}else{map.setView([51,4],6);}
            </script></body></html>
        """.trimIndent()
        view.loadDataWithBaseURL("https://drivefree.local/", html, "text/html", "UTF-8", null)
    })
}
