package fr.babeuloula.tapshot.domain.replay

import fr.babeuloula.tapshot.domain.fixtures.trace.ReplayResult
import fr.babeuloula.tapshot.domain.fixtures.trace.SensorTraceCsv
import fr.babeuloula.tapshot.domain.fixtures.trace.TraceReplay
import fr.babeuloula.tapshot.domain.fixtures.trace.TraceScenario
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.io.File

/**
 * Tests de rejeu (SPEC §10, niveau 3) : chaque trace étiquetée de `src/test/resources/traces` passe
 * dans le vrai pipeline, et le nombre de gestes qui déclenchent l'action doit être celui de son
 * étiquette. Le rapport (scénario, attendu, obtenu, faux positifs et négatifs) est écrit dans
 * `build/reports/trace-replay.md` et affiché dans la sortie des tests.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TraceReplayTest {
    private val results = mutableMapOf<String, ReplayResult>()

    @ParameterizedTest(name = "{0}")
    @MethodSource("traceFiles")
    fun `each trace triggers exactly its expected gestures`(file: File) {
        val trace = file.bufferedReader().use(SensorTraceCsv::read)

        val result = runBlocking { TraceReplay.replay(trace) }
        results[file.name] = result

        assertEquals(trace.expectedGestures, result.detected) { "${file.name}: $result" }
    }

    @Test
    fun `covers every scenario of the specification`() {
        val scenarios = traceFiles().map { it.bufferedReader().use(SensorTraceCsv::read).scenario }.toSet()

        assertEquals(TraceScenario.entries.toSet(), scenarios)
    }

    @Test
    fun `the gates are what keeps table and pocket knocks from triggering`() {
        val guarded =
            traceFiles()
                .map { it.bufferedReader().use(SensorTraceCsv::read) }
                .filter { it.scenario == TraceScenario.TAPPING_TABLE || it.scenario == TraceScenario.POCKET }
                .map { runBlocking { TraceReplay.replay(it) } }

        assertTrue(guarded.all { it.blocked > 0 && it.detected == 0 }, "$guarded")
    }

    @AfterAll
    fun writeReport() {
        val report =
            buildString {
                appendLine("| Trace | Scénario | Attendu | Obtenu | Bloqués | Faux positifs | Faux négatifs |")
                appendLine("|---|---|---|---|---|---|---|")
                results.toSortedMap().forEach { (name, r) ->
                    appendLine(
                        "| $name | ${r.scenario} | ${r.expected} | ${r.detected} | ${r.blocked} | ${r.falsePositives} | ${r.falseNegatives} |",
                    )
                }
            }
        File(REPORT).apply { parentFile.mkdirs() }.writeText(report)
        println(report)
    }

    /** Toutes les traces versionnées. */
    fun traceFiles(): List<File> =
        File(requireNotNull(javaClass.getResource("/traces")).toURI())
            .listFiles { file -> file.extension == "csv" }
            .orEmpty()
            .sortedBy { it.name }

    private companion object {
        // Relatif au module :domain, dossier de travail des tests Gradle.
        const val REPORT = "build/reports/trace-replay.md"
    }
}
