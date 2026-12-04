package fr.babeuloula.tapshot.debug.trace

import fr.babeuloula.tapshot.di.IoDispatcher
import fr.babeuloula.tapshot.domain.fixtures.trace.SensorTrace
import fr.babeuloula.tapshot.domain.fixtures.trace.SensorTraceCsv
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Clock
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Named

/**
 * Range les traces enregistrées en CSV dans le stockage privé de l'application (SPEC §10), d'où la
 * feuille de partage les exporte par `FileProvider`. Debug seulement.
 *
 * @param directory dossier des traces (`files/traces`).
 */
class TraceFileStore
    @Inject
    constructor(
        @param:Named(TRACES_DIRECTORY) private val directory: File,
        private val clock: Clock,
        @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) {
        /** Écrit [trace] dans un nouveau fichier `<scénario>-<date>.csv` et le renvoie. */
        suspend fun save(trace: SensorTrace): File =
            withContext(ioDispatcher) {
                directory.mkdirs()
                val stamp = FILE_DATE.format(clock.instant().atOffset(ZoneOffset.UTC))
                val file = File(directory, "${trace.scenario.name.lowercase()}-$stamp.csv")
                file.bufferedWriter().use { SensorTraceCsv.write(trace, it) }
                file
            }

        /** Noms des traces rangées, la plus récente d'abord. */
        suspend fun list(): List<String> =
            withContext(ioDispatcher) {
                directory
                    .listFiles { file -> file.extension == "csv" }
                    .orEmpty()
                    .sortedByDescending { it.lastModified() }
                    .map { it.name }
            }

        /** Relit la trace rangée sous [name]. */
        suspend fun load(name: String): SensorTrace =
            withContext(ioDispatcher) { File(directory, name).bufferedReader().use(SensorTraceCsv::read) }

        /** Nom du dossier des traces, partagé avec `res/xml/trace_paths.xml`. */
        companion object {
            /** Qualificateur Hilt du dossier des traces. */
            const val TRACES_DIRECTORY: String = "traces"

            private val FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
        }
    }
