package me.frankv.staaaaaaaaaaaack;

/** One instance per server. All durations are in ticks or nanoseconds, never wall-clock item age. */
final class LoadPolicy {
    static final int GRACE = 20;
    static final int NORMAL_LIFETIME = 6000;
    private static final int WINDOW = 20;
    private static final int SUSTAINED = 100;
    // More than two stationary neighbour search intervals (40 ticks each).
    private static final int QUIET = 100;
    private final long[] server = new long[WINDOW], items = new long[WINDOW];
    private long serverTime, itemTime;
    private int index, pressureTicks, quietTicks, candidates, nextPreflight;
    private boolean spent;

    void sample(long tickNanos, long itemNanos) {
        serverTime += tickNanos - server[index];
        itemTime += itemNanos - items[index];
        server[index] = tickNanos;
        items[index] = itemNanos;
        index = (index + 1) % WINDOW;
        if (!spent) nextPreflight = 0; // The previous cursor may now be beyond the last candidate.
        candidates = 0;
        spent = false;
        if (serverTime <= WINDOW * 50_000_000L || itemTime < WINDOW * 5_000_000L) {
            pressureTicks = quietTicks = nextPreflight = 0;
        } else if (pressureTicks < SUSTAINED) {
            pressureTicks++;
        } else if (quietTicks < QUIET) {
            quietTicks++;
        }
    }

    boolean merging() { return pressureTicks == SUSTAINED; }
    void merged() { quietTicks = 0; }

    // Only one crowded candidate may run the local preflight per tick. If a
    // candidate is vetoed, start after its ordinal on the next tick instead
    // of repeatedly starving every candidate later in the tick order.
    boolean permitExpiry(int localEntities) {
        if (!merging() || quietTicks < QUIET || spent || localEntities < 16) return false;
        if (candidates++ < nextPreflight) return false;
        spent = true;
        nextPreflight = 0;
        return true;
    }

    void expiryVetoed() { nextPreflight = candidates; }
}
