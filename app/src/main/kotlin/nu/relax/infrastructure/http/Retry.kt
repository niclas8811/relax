package nu.relax.infrastructure.http

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private val logger = KotlinLogging.logger("nu.relax.retry")

/**
 * Simple retry helper for flaky external calls.
 * Retries the block up to [attempts] times with a fixed [delayMs] between attempts.
 * The last attempt always propagates the exception.
 */
suspend fun <T> retry(
    attempts: Int = 3,
    delayMs: Long = 400,
    block: suspend () -> T,
): T {
    repeat(attempts - 1) { attempt ->
        try {
            return block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn(e) { "external call failed (attempt ${attempt + 1}/$attempts), retrying..." }
            delay(delayMs.milliseconds)
        }
    }
    return block() // final attempt — let any exception surface
}
