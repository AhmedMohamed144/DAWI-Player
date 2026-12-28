package com.dawi.player.data

object PlayRules {
    fun counted(listenedMs: Long, durationMs: Long): Boolean =
        listenedMs >= 30_000L || (durationMs > 0L && listenedMs >= durationMs / 2L)

    fun skipped(listenedMs: Long, counted: Boolean): Boolean =
        listenedMs < 15_000L && !counted

    fun shouldFlush(listenedMs: Long): Boolean = listenedMs >= 5_000L
}
