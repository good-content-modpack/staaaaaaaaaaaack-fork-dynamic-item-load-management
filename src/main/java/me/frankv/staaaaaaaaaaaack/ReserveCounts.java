package me.frankv.staaaaaaaaaaaack;

/** The network/save reserve is an int; the visible stack is a separate count. */
public final class ReserveCounts {
    private ReserveCounts() {}

    public record Split(int visible, int reserve) {}

    public static int loadedReserve(boolean hasVisibleStack, int savedReserve) {
        return hasVisibleStack && savedReserve > 0 ? savedReserve : 0;
    }

    public static long total(int visible, int reserve) {
        return (long) visible + reserve;
    }

    public static Split refill(int visible, int reserve, int capacity) {
        if (capacity <= visible || reserve <= 0) return new Split(visible, reserve);
        int move = Math.min(capacity - visible, reserve);
        return new Split(visible + move, reserve - move);
    }

    /** Null means the receiving entity cannot represent the entire transfer. */
    public static Split merge(int visible, int reserve, int capacity, int maxReserve, long incoming) {
        if (visible <= 0 || visible > capacity || reserve < 0 || maxReserve < 0 || incoming <= 0) return null;
        long current = total(visible, reserve);
        if (incoming > (long) capacity + maxReserve - current) return null;
        long combined = current + incoming;
        int front = (int) Math.min(capacity, combined);
        return new Split(front, (int) (combined - front));
    }
}
