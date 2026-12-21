package pl.kognitest

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

class MainActivity : ComponentActivity() {
    /** Znacznik czasu treningu z powiadomienia o odroczonym przypomnieniu (0 = brak). */
    private val delayedTs = mutableLongStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        val storage = Storage(SharedPrefsStore(applicationContext))
        val scheduler = object : ReviewScheduler {
            override fun schedule(timestamp: Long, index: Int, delayMs: Long) =
                DelayedRecall.schedule(applicationContext, timestamp, index, delayMs)

            override fun cancel(timestamp: Long, index: Int) = DelayedRecall.cancel(applicationContext, timestamp, index)

            override fun mindfulReminders(hours: List<Int>) = MindfulReminder.schedule(applicationContext, hours)
        }
        if (savedInstanceState == null) delayedTs.longValue = intent?.getLongExtra(EXTRA_DELAYED_TS, 0L) ?: 0L
        setContent {
            KogniTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        App(storage, scheduler, delayedTs.longValue) { delayedTs.longValue = 0L }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        delayedTs.longValue = intent.getLongExtra(EXTRA_DELAYED_TS, 0L)
    }
}

