package com.mathesh.callassistant.detector

import org.junit.Assert.*
import org.junit.Test

class CallDirectionClassifierTest {

    @Test
    fun `detects outgoing call when system type is outgoing`() {
        val result = CallDirectionClassifier.classify(
            wasIncoming = false,
            wasOutgoing = true,
            wasAnswered = false,
            systemCallType = 2
        )
        assertEquals(CallDirectionClassifier.TYPE_OUTGOING, result)
        assertFalse(CallDirectionClassifier.isMissedOrRejected(result))
    }

    @Test
    fun `detects incoming answered call`() {
        val result = CallDirectionClassifier.classify(
            wasIncoming = true,
            wasOutgoing = false,
            wasAnswered = true,
            systemCallType = 1
        )
        assertEquals(CallDirectionClassifier.TYPE_INCOMING, result)
        assertFalse(CallDirectionClassifier.isMissedOrRejected(result))
    }

    @Test
    fun `detects missed and rejected calls`() {
        val missed = CallDirectionClassifier.classify(
            wasIncoming = true,
            wasOutgoing = false,
            wasAnswered = false,
            systemCallType = 3
        )
        val rejected = CallDirectionClassifier.classify(
            wasIncoming = true,
            wasOutgoing = false,
            wasAnswered = false,
            systemCallType = 5
        )
        assertEquals(CallDirectionClassifier.TYPE_MISSED, missed)
        assertEquals(CallDirectionClassifier.TYPE_REJECTED, rejected)
        assertTrue(CallDirectionClassifier.isMissedOrRejected(missed))
        assertTrue(CallDirectionClassifier.isMissedOrRejected(rejected))
    }

    @Test
    fun `falls back to state flags when system call log is null`() {
        val outgoing = CallDirectionClassifier.classify(
            wasIncoming = false,
            wasOutgoing = true,
            wasAnswered = false,
            systemCallType = null
        )
        val missed = CallDirectionClassifier.classify(
            wasIncoming = true,
            wasOutgoing = false,
            wasAnswered = false,
            systemCallType = null
        )
        assertEquals(CallDirectionClassifier.TYPE_OUTGOING, outgoing)
        assertEquals(CallDirectionClassifier.TYPE_MISSED, missed)
    }

    @Test
    fun `never classifies answered or non-zero duration calls as missed`() {
        val answeredOverridingStaleSystemType = CallDirectionClassifier.classify(
            wasIncoming = true,
            wasOutgoing = false,
            wasAnswered = true,
            systemCallType = 3,
            durationSeconds = 0L
        )
        assertEquals(CallDirectionClassifier.TYPE_INCOMING, answeredOverridingStaleSystemType)
        assertFalse(CallDirectionClassifier.isMissedOrRejected(answeredOverridingStaleSystemType))

        val positiveDuration = CallDirectionClassifier.classify(
            wasIncoming = true,
            wasOutgoing = false,
            wasAnswered = false,
            systemCallType = 3,
            durationSeconds = 12L
        )
        assertEquals(CallDirectionClassifier.TYPE_INCOMING, positiveDuration)
        assertFalse(CallDirectionClassifier.isMissedOrRejected(positiveDuration))

        val answeredExternally = CallDirectionClassifier.classify(
            wasIncoming = true,
            wasOutgoing = false,
            wasAnswered = false,
            systemCallType = 7,
            durationSeconds = 0L
        )
        assertEquals(CallDirectionClassifier.TYPE_INCOMING, answeredExternally)
    }

    @Test
    fun `prefers explicit system call type over stale outgoing flag`() {
        val missed = CallDirectionClassifier.classify(
            wasIncoming = false,
            wasOutgoing = true,
            wasAnswered = false,
            systemCallType = 3,
            durationSeconds = 0L
        )
        assertEquals(CallDirectionClassifier.TYPE_MISSED, missed)
    }
}
