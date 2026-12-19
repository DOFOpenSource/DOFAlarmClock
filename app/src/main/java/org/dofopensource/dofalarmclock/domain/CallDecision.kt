package org.dofopensource.dofalarmclock.domain

enum class CallAction {
    RING_NOW,
    WAIT_FOR_CALL_END,
    SKIP,
}

object CallDecisionResolver {
    fun decide(
        callAware: Boolean,
        inCall: Boolean,
        policy: CallPolicy,
    ): CallAction {
        if (!callAware || !inCall) {
            return CallAction.RING_NOW
        }
        return when (policy) {
            CallPolicy.DELAY_AFTER_CALL -> CallAction.WAIT_FOR_CALL_END
            CallPolicy.SILENT_SKIP -> CallAction.SKIP
        }
    }
}
