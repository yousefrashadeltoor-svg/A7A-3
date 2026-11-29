package com.dayflow.domain.scheduling

/**
 * Collision-free request-code allocation for PendingIntents.
 *
 * Each owner type owns a fixed 10,000-wide band. Within the band, codes are handed out to concrete
 * triggers and remembered in [RequestCodeRegistry], so a trigger always re-uses the code it was
 * given: cancelling and re-scheduling an alarm cannot leave an orphan PendingIntent behind, which is
 * the classic cause of "the alarm rings twice" bugs.
 */
public object RequestCodeAllocator {

    private const val BAND_SIZE: Int = 10_000
    private val order: List<TriggerOwner> = TriggerOwner.entries.toList()

    public fun rangeFor(owner: TriggerOwner): IntRange {
        val index = order.indexOf(owner)
        val start = index * BAND_SIZE
        return start until start + BAND_SIZE
    }

    public fun isValid(owner: TriggerOwner, code: Int): Boolean = code in rangeFor(owner)

    public fun codeFor(owner: TriggerOwner, slot: Int): Int {
        require(slot in 0 until BAND_SIZE) { "Slot $slot outside the band for $owner" }
        return rangeFor(owner).first + slot
    }
}

/**
 * Immutable registry of live request codes.
 *
 * Kept as a value type so it can be persisted in one transaction and reasoned about in tests: every
 * allocation is a pure function of the previous registry.
 */
public class RequestCodeRegistry private constructor(
    private val byCode: Map<Int, String>,
    private val bySlot: Map<String, Int>,
    private val nextFree: Map<TriggerOwner, Int>,
) {
    public fun requestCodeFor(owner: TriggerOwner, triggerKey: String): Pair<Int, RequestCodeRegistry> {
        bySlot[triggerKey]?.let { return it to this }
        val band = RequestCodeAllocator.rangeFor(owner)
        var candidate = nextFree[owner] ?: 0
        while (byCode.containsKey(band.first + candidate) && candidate < band.last - band.first + 1) {
            candidate++
        }
        require(candidate < band.last - band.first + 1) {
            "Request-code band for $owner is exhausted (${band.first}..${band.last})"
        }
        val code = band.first + candidate
        val updated = RequestCodeRegistry(
            byCode = byCode + (code to triggerKey),
            bySlot = bySlot + (triggerKey to code),
            nextFree = nextFree + (owner to candidate + 1),
        )
        return code to updated
    }

    public fun release(triggerKey: String): RequestCodeRegistry {
        val code = bySlot[triggerKey] ?: return this
        return RequestCodeRegistry(
            byCode = byCode - code,
            bySlot = bySlot - triggerKey,
            nextFree = nextFree,
        )
    }

    public fun liveCodes(): Map<Int, String> = byCode

    public fun codeOf(triggerKey: String): Int? = bySlot[triggerKey]

    public companion object {
        public fun empty(): RequestCodeRegistry = RequestCodeRegistry(emptyMap(), emptyMap(), emptyMap())

        /** Rebuilds the registry from persisted rows, rejecting any code that sits outside its band. */
        public fun fromPersisted(rows: List<Triple<TriggerOwner, String, Int>>): RequestCodeRegistry {
            var registry = empty()
            for ((owner, key, code) in rows) {
                require(RequestCodeAllocator.isValid(owner, code)) {
                    "Persisted code $code is outside the band for $owner"
                }
                registry = RequestCodeRegistry(
                    byCode = registry.byCode + (code to key),
                    bySlot = registry.bySlot + (key to code),
                    nextFree = registry.nextFree + (owner to (code - RequestCodeAllocator.rangeFor(owner).first + 1)),
                )
            }
            return registry
        }
    }
}
