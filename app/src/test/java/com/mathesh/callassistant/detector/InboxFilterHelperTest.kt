package com.mathesh.callassistant.detector

import com.mathesh.callassistant.data.CallLogEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class InboxFilterHelperTest {

    private val sampleLogs = listOf(
        CallLogEntity(
            id = 1,
            phoneNumber = "9876543210",
            contactName = "Arun",
            callType = "INCOMING",
            status = "ANSWERED"
        ),
        CallLogEntity(
            id = 2,
            phoneNumber = "9123456789",
            contactName = "Priya",
            callType = "MISSED",
            autoReplySent = true,
            autoReplyContent = "Hi Priya, Mathesh cannot answer",
            callerReplyMessage = "Call me back urgent",
            status = "REPLIED",
            isUrgent = true
        ),
        CallLogEntity(
            id = 3,
            phoneNumber = "9988776655",
            contactName = "Karthik",
            callType = "OUTGOING",
            status = "OUTGOING"
        ),
        CallLogEntity(
            id = 4,
            phoneNumber = "9000011111",
            contactName = "Mom",
            callType = "SMS_OUTGOING",
            autoReplySent = true,
            autoReplyContent = "Reached safely",
            status = "SMS_SENT"
        )
    )

    @Test
    fun filtersCallsReceivedCallsSentMessagesReceivedAndMessagesSentSeparately() {
        assertEquals(4, InboxFilterHelper.countFor(sampleLogs, InboxFilter.ALL))
        assertEquals(2, InboxFilterHelper.countFor(sampleLogs, InboxFilter.CALLS_RECEIVED))
        assertEquals(1, InboxFilterHelper.countFor(sampleLogs, InboxFilter.CALLS_SENT))
        assertEquals(1, InboxFilterHelper.countFor(sampleLogs, InboxFilter.MESSAGES_RECEIVED))
        assertEquals(2, InboxFilterHelper.countFor(sampleLogs, InboxFilter.MESSAGES_SENT))
        assertEquals(1, InboxFilterHelper.countFor(sampleLogs, InboxFilter.URGENT))

        val outCalls = InboxFilterHelper.filter(sampleLogs, InboxFilter.CALLS_SENT)
        assertEquals(listOf(3L), outCalls.map { it.id })

        val msgIn = InboxFilterHelper.filter(sampleLogs, InboxFilter.MESSAGES_RECEIVED)
        assertEquals(listOf(2L), msgIn.map { it.id })

        val msgOut = InboxFilterHelper.filter(sampleLogs, InboxFilter.MESSAGES_SENT, query = "Reached")
        assertEquals(listOf(4L), msgOut.map { it.id })
    }
}
