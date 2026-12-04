package fr.babeuloula.tapshot.debug.trace

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import fr.babeuloula.tapshot.R
import fr.babeuloula.tapshot.ui.theme.TapShotTheme
import java.io.File

/**
 * Enregistreur de traces des capteurs (SPEC §10), **debug seulement** : déclaré dans le manifeste
 * de `src/debug`, avec sa propre icône « TapShot traces », il n'existe pas dans la release.
 */
@AndroidEntryPoint
class TraceRecorderActivity : ComponentActivity() {
    private val viewModel: TraceRecorderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) {
                viewModel.uiEffects.collect { effect ->
                    when (effect) {
                        is TraceRecorderEffect.ShareTrace -> share(effect.file)
                    }
                }
            }
            TapShotTheme {
                TraceRecorderScreen(state, viewModel::onEvent)
            }
        }
    }

    private fun share(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName$AUTHORITY_SUFFIX", file)
        val send =
            Intent(Intent.ACTION_SEND)
                .setType("text/csv")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_SUBJECT, file.name)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(send, getString(R.string.trace_share)))
    }

    private companion object {
        /** Suffixe de l'autorité du `FileProvider` des traces, déclaré dans le manifeste de debug. */
        const val AUTHORITY_SUFFIX = ".traces"
    }
}
