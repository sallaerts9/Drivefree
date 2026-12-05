# DriveFree

DriveFree is een zelfstandige Android-app voor ritregistratie en navigatie.

## Ontwikkelversie 0.4.0
- GPS-ritregistratie via foreground location service.
- Afstand, duur, gemiddelde en maximumsnelheid.
- GPS-routepunten lokaal opslaan in Room; database wordt via migratie bijgewerkt.
- Ritroute terug bekijken op OpenStreetMap (Leaflet).
- Bestemming zoeken via Nominatim en autoroute/aanwijzingen via OSRM.
- Nederlandse tekst-naar-spraak; aanwijzingen handmatig doorlopen.
- Eerste Android Auto Car App Library-service met DriveFree-startscherm.

## Beperkingen
- Navigatie is een prototype: geen automatische afslagdetectie, herberekening, live kaartnavigatie of aankomstschatting.
- Android Auto toont voorlopig een eenvoudige startpagina. Kaartweergave en turn-by-turn navigatie in het autoscherm moeten nog worden gebouwd en getest.
- Geocoding, routeberekening en kaarttegels gebruiken externe OpenStreetMap-gerelateerde diensten. Fair-use-limieten en netwerkbeschikbaarheid gelden.
- Routekaart vereist internet. Ritgegevens worden lokaal opgeslagen.
- Locatie- en meldingsmachtigingen zijn nodig; Android-batterijbeheer kan achtergrondregistratie beperken.

## Bouwen
Open in Android Studio of voer gradle assembleDebug uit met JDK 17 en Android SDK 35. GitHub Actions bouwt een debug-APK als de build slaagt.

## Privacy
Geen live locatie delen. GPS-routepunten worden lokaal opgeslagen. Externe route- en bestemmingsdiensten ontvangen de gegevens die nodig zijn voor zoeken en routeberekening.
