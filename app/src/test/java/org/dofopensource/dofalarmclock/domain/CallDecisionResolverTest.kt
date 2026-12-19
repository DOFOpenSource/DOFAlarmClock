package org.dofopensource.dofalarmclock.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CallDecisionResolverTest {
    @Test
    fun `delay policy waits when call aware and in call`() {
        assertEquals(
            CallAction.WAIT_FOR_CALL_END,
            CallDecisionResolver.decide(
                callAware = true,
                inCall = true,
                policy = CallPolicy.DELAY_AFTER_CALL,
            ),
        )
    }

    @Test
    fun `skip policy skips when call aware and in call`() {
        assertEquals(
            CallAction.SKIP,
            CallDecisionResolver.decide(
                callAware = true,
                inCall = true,
                policy = CallPolicy.SILENT_SKIP,
            ),
        )
    }

    @Test
    fun `idle call state rings immediately for both policies`() {
        assertEquals(
            CallAction.RING_NOW,
            CallDecisionResolver.decide(
                callAware = true,
                inCall = false,
                policy = CallPolicy.DELAY_AFTER_CALL,
            ),
        )
        assertEquals(
            CallAction.RING_NOW,
            CallDecisionResolver.decide(
                callAware = true,
                inCall = false,
                policy = CallPolicy.SILENT_SKIP,
            ),
        )
    }

    @Test
    fun `permission denial degrades to ring normally`() {
        assertEquals(
            CallAction.RING_NOW,
            CallDecisionResolver.decide(
                callAware = false,
                inCall = true,
                policy = CallPolicy.SILENT_SKIP,
            ),
        )
        assertEquals(
            CallAction.RING_NOW,
            CallDecisionResolver.decide(
                callAware = false,
                inCall = true,
                policy = CallPolicy.DELAY_AFTER_CALL,
            ),
        )
    }
}
