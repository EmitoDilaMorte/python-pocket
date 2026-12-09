package dev.pythonbook.pocket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import dev.pythonbook.pocket.ui.PocketTheme
import dev.pythonbook.pocket.ui.ReaderRoute

class MainActivity : ComponentActivity() {

    private val viewModel: ReaderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PocketTheme {
                ReaderRoute(viewModel)
            }
        }

        // Debug-only device check:
        //   adb shell am start -n dev.pythonbook.pocket/.MainActivity --ez probe true
        if (intent?.getBooleanExtra("probe", false) == true) {
            Thread {
                dev.pythonbook.pocket.execprobe.PythonProbe.run(applicationContext)
            }.start()
        }
    }
}