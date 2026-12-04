package fr.babeuloula.tapshot.domain.replay

import fr.babeuloula.tapshot.domain.fixtures.trace.SensorTraceCsv
import fr.babeuloula.tapshot.domain.fixtures.trace.SyntheticTraces
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.File
import java.io.StringWriter

/**
 * Les traces synthétiques versionnées sont exactement celles que produit le générateur : un
 * changement des signaux de test sans `./gradlew :domain:generateSyntheticTraces` est repéré ici.
 */
class SyntheticTracesTest {
    @Test
    fun `the versioned synthetic traces are up to date`() {
        SyntheticTraces.all().forEach { trace ->
            val file =
                File(
                    requireNotNull(
                        javaClass.getResource("/traces/${SyntheticTraces.fileName(trace.scenario)}"),
                    ).toURI(),
                )
            val expected = StringWriter().also { SensorTraceCsv.write(trace, it) }.toString()

            assertEquals(
                expected,
                file.readText(),
                "${file.name} is stale: run ./gradlew :domain:generateSyntheticTraces",
            )
        }
    }
}
