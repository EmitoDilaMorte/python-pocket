package dev.pythonbook.pocket.playground

/** Fixed budgets for the playground so one command cannot exhaust the device. */
data class PlaygroundLimits(
    val maxArguments: Int = 32,
    val maxArgumentLength: Int = 512,
    val maxOutputBytes: Int = 256 * 1024,
    val maxFileBytes: Int = 2 * 1024 * 1024,
    val maxProjects: Int = 100,

    /**
     * Interactive programs can legitimately wait for input, so this only bounds
     * a stalled run. The book's Run button uses a shorter budget of its own.
     */
    val runTimeoutMs: Long = 300_000,
) {
    companion object {
        val Default = PlaygroundLimits()
    }
}
