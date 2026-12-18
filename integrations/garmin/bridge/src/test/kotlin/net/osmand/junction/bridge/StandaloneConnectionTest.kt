package net.osmand.junction.bridge

import org.junit.Assert.*
import org.junit.Test

class StandaloneConnectionTest {
    private val scene = mapOf<String, Any>("session" to "route-a", "generation" to 3, "seq" to 12,
        "state" to "active", "geometryMode" to "map_context")
    private fun ack(session: String = "route-a", seq: Int = 12, state: String = "active") =
        mapOf("displayedSession" to session, "displayedGeneration" to 3,
            "displayedSeq" to seq, "displayedState" to state)

    @Test fun missingWatchExpiresAtThirtySeconds() {
        val connection = StandaloneConnection(100)
        assertFalse(connection.expired(30_099))
        assertTrue(connection.expired(30_100))
    }

    @Test fun sdkSendAndUnmatchedOrStaleAcknowledgementsNeverProveReadiness() {
        val connection = StandaloneConnection(0)
        connection.offered(scene)
        assertFalse(connection.acknowledged)
        assertFalse(connection.request(ack(session = "previous-route"), 1000))
        assertFalse(connection.request(ack(seq = 11), 2000))
        assertFalse(connection.request(ack(state = "stale_source"), 3000))
        assertFalse(connection.acknowledged)
        assertTrue(connection.expired(30_000))
    }

    @Test fun pollsWithoutDrawingAcknowledgementDoNotExtendInitialDeadline() {
        val connection = StandaloneConnection(0)
        repeat(29) { assertFalse(connection.request(emptyMap<String, Any>(), (it + 1) * 1000L)) }
        connection.offered(scene)
        assertFalse(connection.request(ack(), 30_000))
        assertTrue(connection.expired(30_000))
    }

    @Test fun loadingFramesCannotAnnounceWatchReadiness() {
        val connection = StandaloneConnection(0)
        connection.offered(scene + ("geometryMode" to "unavailable"))
        assertFalse(connection.request(ack(), 1000))
        assertFalse(connection.acknowledged)
        connection.offered(scene + ("seq" to 13))
        assertTrue(connection.request(ack(seq = 13), 2000))
    }

    @Test fun nativeArrivalScreenCanEstablishReadinessWithoutRoadGeometry() {
        val connection = StandaloneConnection(0)
        connection.offered(scene + mapOf("state" to "arrived", "geometryMode" to "unavailable"))
        assertTrue(connection.request(ack(state = "arrived"), 1000))
    }

    @Test fun actualAcknowledgementAndLaterRequestsKeepAnActiveWatchConnected() {
        val connection = StandaloneConnection(0)
        connection.offered(scene)
        assertTrue(connection.request(ack(), 2000))
        assertTrue(connection.acknowledged)
        assertFalse(connection.request(ack(), 10_000))
        assertFalse(connection.expired(39_999))
        assertTrue(connection.expired(40_000))
    }

    @Test fun disconnectIsBoundedAndRequiresANewAcknowledgement() {
        val connection = StandaloneConnection(0)
        connection.offered(scene)
        assertTrue(connection.request(ack(), 1000))
        connection.connectionLost(2000)
        assertFalse(connection.acknowledged)
        assertFalse(connection.request(ack(), 3000))
        connection.connectionLost(20_000)
        assertTrue(connection.expired(32_000))
    }

    @Test fun reconnectCanAcknowledgeFreshDeliveryWithinTheBound() {
        val connection = StandaloneConnection(0)
        connection.offered(scene)
        assertTrue(connection.request(ack(), 1000))
        connection.connectionLost(2000)
        connection.offered(scene)
        assertTrue(connection.request(ack(state = "arrived"), 4000))
        assertFalse(connection.expired(32_000))
        assertTrue(connection.expired(34_000))
    }

    @Test fun oldOfferedFramesAreBoundedAndCannotEstablishReadiness() {
        val connection = StandaloneConnection(0)
        repeat(17) { connection.offered(scene + ("seq" to it)) }
        assertFalse(connection.request(ack(seq = 0), 1000))
        assertTrue(connection.request(ack(seq = 16), 2000))
    }
}
