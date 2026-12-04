package fr.babeuloula.tapshot.domain.service

/**
 * Historique glissant de valeurs horodatées, sur une durée fixe, sans allocation par échantillon
 * (le détecteur en reçoit des centaines par seconde).
 *
 * @param durationNanos durée gardée : les valeurs plus anciennes que la dernière moins cette durée
 * sont oubliées.
 * @param capacity nombre maximal de valeurs gardées, au-delà duquel les plus anciennes sont oubliées.
 */
internal class SignalWindow(
    private val durationNanos: Long,
    private val capacity: Int = DEFAULT_CAPACITY,
) {
    private val timestamps = LongArray(capacity)
    private val values = FloatArray(capacity)
    private var first = 0
    private var size = 0

    /** Ajoute [value] mesurée à [timestampNanos] et oublie ce qui est sorti de la fenêtre. */
    fun add(
        timestampNanos: Long,
        value: Float,
    ) {
        if (size == capacity) drop()
        val index = (first + size) % capacity
        timestamps[index] = timestampNanos
        values[index] = value
        size++
        while (size > 0 && timestamps[first] < timestampNanos - durationNanos) drop()
    }

    /** Plus grande valeur mesurée dans `[fromNanos, toNanos]`, ou `null` s'il n'y en a aucune. */
    fun maxIn(
        fromNanos: Long,
        toNanos: Long,
    ): Float? = valuesIn(fromNanos, toNanos).maxOrNull()

    /** Moyenne quadratique des valeurs de `[fromNanos, toNanos[`, ou `null` s'il n'y en a aucune. */
    fun rmsIn(
        fromNanos: Long,
        untilNanos: Long,
    ): Float? {
        val inRange = valuesIn(fromNanos, untilNanos - 1)
        if (inRange.isEmpty()) return null
        return kotlin.math.sqrt(inRange.sumOf { it.toDouble() * it } / inRange.size).toFloat()
    }

    /** Médiane des valeurs de `[fromNanos, toNanos]`, ou `null` s'il n'y en a aucune. */
    fun medianIn(
        fromNanos: Long,
        toNanos: Long,
    ): Float? {
        val sorted = valuesIn(fromNanos, toNanos).sorted()
        return if (sorted.isEmpty()) null else sorted[sorted.size / 2]
    }

    /** Oublie toutes les valeurs. */
    fun clear() {
        first = 0
        size = 0
    }

    private fun valuesIn(
        fromNanos: Long,
        toNanos: Long,
    ): List<Float> =
        (0 until size)
            .map { (first + it) % capacity }
            .filter { timestamps[it] in fromNanos..toNanos }
            .map { values[it] }

    private fun drop() {
        first = (first + 1) % capacity
        size--
    }

    private companion object {
        /** Plus de deux secondes à 400 Hz : large au-dessus des 200 Hz demandés. */
        const val DEFAULT_CAPACITY = 1024
    }
}
