package be.drivefree.app
import androidx.car.app.CarAppService
import androidx.car.app.Session
import androidx.car.app.Screen
import androidx.car.app.CarContext
import androidx.car.app.validation.HostValidator
import androidx.car.app.model.Action
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template

class DriveFreeCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    override fun onCreateSession(): Session = DriveFreeCarSession()
}
private class DriveFreeCarSession : Session() {
    override fun onCreateScreen(intent: android.content.Intent): Screen = DriveFreeCarScreen(carContext)
}
private class DriveFreeCarScreen(carContext: CarContext) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val pane = Pane.Builder()
            .addRow(Row.Builder().setTitle("Ritregistratie en navigatie beheer je op je telefoon.").build())
            .addRow(Row.Builder().setTitle("Start je bestemming op je telefoon voordat je vertrekt.").build())
            .setHeaderAction(Action.APP_ICON).build()
        return PaneTemplate.Builder(pane).setTitle("DriveFree").setHeaderAction(Action.APP_ICON).build()
    }
}
