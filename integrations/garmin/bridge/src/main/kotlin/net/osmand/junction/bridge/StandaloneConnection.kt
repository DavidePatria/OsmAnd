package net.osmand.junction.bridge

/** Connection liveness only; OsmAnd remains the sole owner of navigation state. */
internal class StandaloneConnection(startedAt: Long) {
    private data class Frame(val session: String, val generation: Int, val seq: Int)
    private val offered = ArrayDeque<Frame>()
    private var deadline = startedAt + TIMEOUT_MS
    var acknowledged = false
        private set

    fun expired(now: Long): Boolean = now >= deadline

    fun connectionLost(now: Long) {
        // Repeated SDK disconnect callbacks must not keep extending the window.
        if (acknowledged) deadline = now + TIMEOUT_MS
        acknowledged = false
        offered.clear()
    }

    fun offered(scene: Map<String, Any>) {
        // Loading scenes can have state=active but no diagram to display yet.
        if (scene["state"] != "arrived" && (scene["state"] != "active" ||
                scene["geometryMode"] !in listOf("map_context", "layer_context", "route_only"))) return
        val frame = frame(scene, "session", "generation", "seq") ?: return
        offered.addLast(frame)
        while (offered.size > 16) offered.removeFirst()
    }

    /** A matching drawing acknowledgement, never SDK send success, establishes readiness. */
    fun request(message: Map<*, *>, now: Long): Boolean {
        if (expired(now)) return false
        val wasAcknowledged = acknowledged
        val frame = frame(message, "displayedSession", "displayedGeneration", "displayedSeq")
        if (frame in offered && message["displayedState"] in listOf("active", "arrived")) {
            acknowledged = true
        }
        // Until the first real acknowledgement, even continuous polls have a fixed bound.
        if (acknowledged) deadline = now + TIMEOUT_MS
        return acknowledged && !wasAcknowledged
    }

    private fun frame(value: Map<*, *>, session: String, generation: String, seq: String): Frame? {
        return Frame(value[session] as? String ?: return null,
            value[generation] as? Int ?: return null, value[seq] as? Int ?: return null)
    }

    companion object {
        const val TIMEOUT_MS = 30_000L
    }
}
