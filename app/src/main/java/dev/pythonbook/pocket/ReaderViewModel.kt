package dev.pythonbook.pocket

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.pythonbook.pocket.book.BookUris
import dev.pythonbook.pocket.data.AppPreferences
import dev.pythonbook.pocket.data.ReaderSettings
import dev.pythonbook.pocket.playground.CommandRegistry
import dev.pythonbook.pocket.playground.PlaygroundPaths
import dev.pythonbook.pocket.playground.PlaygroundSession
import dev.pythonbook.pocket.playground.ProjectStore
import dev.pythonbook.pocket.playground.PythonCommands
import dev.pythonbook.pocket.runner.LocalPythonExecutor
import dev.pythonbook.pocket.runner.LocalToolState
import dev.pythonbook.pocket.runner.PythonToolchain
import dev.pythonbook.pocket.runner.SnippetRequest
import dev.pythonbook.pocket.runner.ToolchainInstaller
import dev.pythonbook.pocket.update.UpdateChecker
import dev.pythonbook.pocket.update.UpdateState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

data class ReaderUiState(
    val ready: Boolean = false,
    val startPath: String = BookUris.INDEX,
    val startProgress: Float = 0f,
)

class ReaderViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = AppPreferences(application)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    /** One interpreter run at a time keeps the device cool and the output ordered. */
    private val executionMutex = Mutex()

    private val _settings = MutableStateFlow(ReaderSettings())
    val settings: StateFlow<ReaderSettings> = _settings.asStateFlow()

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val updateChecker = UpdateChecker(
        client = httpClient,
        repository = BuildConfig.UPDATE_REPO,
        currentVersion = BuildConfig.VERSION_NAME,
    )

    private val toolchain = PythonToolchain(application)
    private val executor = LocalPythonExecutor(toolchain)
    private val installer = ToolchainInstaller(application, toolchain)

    private val _localState = MutableStateFlow<LocalToolState>(LocalToolState.Unknown)
    val localState: StateFlow<LocalToolState> = _localState.asStateFlow()

    // ---------------------------------------------------------------- playground

    private val playgroundPaths = PlaygroundPaths(File(application.filesDir, "projects"))
    private val playgroundTools = PythonCommands(toolchain)
    private val playgroundRegistry = CommandRegistry(playgroundPaths, playgroundTools)
    private val projectStore = ProjectStore(playgroundPaths)

    private var playground: PlaygroundSession? = null

    /**
     * One terminal per process, created lazily so the toolchain check is not
     * repeated. Returns `null` when this build has no toolchain at all.
     */
    fun playgroundSession(): PlaygroundSession? {
        if (!playgroundTools.isComplete && _localState.value == LocalToolState.NotPackaged) {
            return null
        }
        return playground ?: PlaygroundSession(
            paths = playgroundPaths,
            registry = playgroundRegistry,
            tools = playgroundTools,
            scope = viewModelScope,
        ).also { playground = it }
    }

    fun projectStore(): ProjectStore = projectStore

    init {
        prepareLocalToolchain()
    }

    /**
     * Unpacks the bundled toolchain once per version. Runs in the background so
     * the reader can start immediately.
     */
    private fun prepareLocalToolchain() {
        viewModelScope.launch {
            val packagedVersion = installer.packagedVersion()
            if (packagedVersion == null) {
                _localState.value = LocalToolState.NotPackaged
                return@launch
            }

            // Version first, completeness second: an older, still-working
            // toolchain must not mask a newer archive.
            if (!toolchain.needsInstall(packagedVersion)) {
                _localState.value = LocalToolState.Ready
                return@launch
            }

            _localState.value = LocalToolState.Installing(0)
            val result = installer.ensureInstalled { progress ->
                _localState.value = LocalToolState.Installing(progress.bytesWritten)
            }

            _localState.value = result.fold(
                onSuccess = {
                    if (toolchain.isComplete) LocalToolState.Ready else LocalToolState.Failed
                },
                onFailure = { LocalToolState.Failed },
            )
        }
    }

    init {
        viewModelScope.launch {
            preferences.settings.collect { _settings.value = it }
        }

        viewModelScope.launch {
            val position = preferences.readingPosition()
            _uiState.value = ReaderUiState(
                ready = true,
                startPath = position?.path ?: BookUris.INDEX,
                startProgress = position?.progress ?: 0f,
            )
        }
    }

    fun setTextZoom(percent: Int) {
        viewModelScope.launch { preferences.setTextZoom(percent) }
    }

    fun clearProgress() {
        viewModelScope.launch { preferences.clearProgress() }
    }

    fun recordProgress(relativePath: String, progress: Float) {
        viewModelScope.launch { preferences.recordProgress(relativePath, progress) }
    }

    suspend fun execute(request: SnippetRequest) = executionMutex.withLock {
        executor.execute(request)
    }

    fun checkForUpdates() {
        if (_updateState.value == UpdateState.Checking) return
        _updateState.value = UpdateState.Checking
        viewModelScope.launch {
            _updateState.value = updateChecker.check()
        }
    }
}
