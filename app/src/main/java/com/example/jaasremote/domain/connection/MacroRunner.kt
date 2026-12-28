package com.example.jaasremote.domain.connection

import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.MacroStep
import com.example.jaasremote.domain.model.RemoteCommand
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/** Result returned after attempting a sequential multi-step macro. */
sealed class MacroExecutionResult {
    data class Completed(val executedSteps: Int) : MacroExecutionResult()
    data class Cancelled(val executedSteps: Int, val reason: String) : MacroExecutionResult()
    data class Failed(val executedSteps: Int, val message: String) : MacroExecutionResult()
    data class Invalid(val message: String) : MacroExecutionResult()
}

/**
 * Executes a 2–5 step TV macro sequentially on the caller's coroutine.
 * Checks connectivity before every step and responds immediately to coroutine cancellation.
 */
object MacroRunner {

    suspend fun execute(
        steps: List<MacroStep>,
        isStillConnected: () -> Boolean,
        onCommand: suspend (RemoteCommand) -> CommandResult,
        onSendText: suspend (String) -> CommandResult,
        delayFn: suspend (Long) -> Unit = { delay(it) },
    ): MacroExecutionResult {
        val sanitized = steps
            .take(MacroStep.MAX_STEPS)
            .map { it.sanitized() }
        if (sanitized.size < MacroStep.MIN_STEPS) {
            return MacroExecutionResult.Invalid("A macro needs ${MacroStep.MIN_STEPS} to ${MacroStep.MAX_STEPS} steps.")
        }

        var completed = 0
        for ((index, step) in sanitized.withIndex()) {
            coroutineContext.ensureActive()
            if (!isStillConnected()) {
                return MacroExecutionResult.Cancelled(
                    executedSteps = completed,
                    reason = "Macro stopped — TV disconnected.",
                )
            }

            val result = if (step.action.isText) {
                if (step.text.isBlank()) {
                    CommandResult.Success()
                } else {
                    onSendText(step.text)
                }
            } else {
                val cmd = step.action.remoteCommand
                    ?: return MacroExecutionResult.Failed(completed, "Unsupported step action.")
                onCommand(cmd)
            }

            when (result) {
                is CommandResult.Success -> completed++
                is CommandResult.NotConnected ->
                    return MacroExecutionResult.Cancelled(completed, result.reason)
                is CommandResult.Unsupported ->
                    return MacroExecutionResult.Failed(
                        completed,
                        "${result.command.label} is not supported over ${result.protocolName}.",
                    )
                is CommandResult.UnsupportedText ->
                    return MacroExecutionResult.Failed(completed, result.reason)
                is CommandResult.Error ->
                    return MacroExecutionResult.Failed(completed, result.message)
            }

            if (index < sanitized.lastIndex) {
                coroutineContext.ensureActive()
                delayFn(step.delayAfterMs)
            }
        }
        return MacroExecutionResult.Completed(completed)
    }
}
