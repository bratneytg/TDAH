package app.chispa

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.chispa.ui.ChispaRoot
import app.chispa.ui.ChispaTheme

class MainActivity : ComponentActivity() {

    private var focusIdeaId by mutableStateOf<String?>(null)
    private var resumeTick by mutableIntStateOf(0)

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { resumeTick++ }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        focusIdeaId = intent?.getStringExtra(Notifier.EXTRA_IDEA_ID)

        val store = IdeaStore.get(this)
        setContent {
            ChispaTheme {
                ChispaRoot(
                    store = store,
                    focusIdeaId = focusIdeaId,
                    resumeTick = resumeTick,
                    onRequestNotifications = { requestNotifications(fromButton = true) },
                    onOpenNotificationSettings = { openNotificationSettings() },
                    onOpenExactAlarmSettings = { openExactAlarmSettings() },
                    onOpenBatterySettings = { openBatterySettings() },
                )
            }
        }

        // Primera vez: pide el permiso para poder avisarte de las ideas nuevas.
        requestNotifications(fromButton = false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        focusIdeaId = intent.getStringExtra(Notifier.EXTRA_IDEA_ID)
    }

    override fun onResume() {
        super.onResume()
        AlarmScheduler.scheduleAll(this)
        IdeaEngine.catchUp(this, notify = false)
        resumeTick++
    }

    private fun requestNotifications(fromButton: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notifier.hasPermission(this)) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (fromButton && !Notifier.canNotify(this)) {
            openNotificationSettings()
        }
    }

    private fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        runCatching { startActivity(intent) }
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))
            runCatching { startActivity(intent) }
        }
    }

    private fun openBatterySettings() {
        runCatching { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
    }
}
