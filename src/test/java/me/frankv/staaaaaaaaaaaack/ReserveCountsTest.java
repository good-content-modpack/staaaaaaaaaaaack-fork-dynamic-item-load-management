package me.frankv.staaaaaaaaaaaack;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReserveCountsTest {
    @Test void twoCompletePickupsBeforeTheNextTickConserveThePile() {
        var first = ReserveCounts.refill(0, 65, 64);
        assertEquals(new ReserveCounts.Split(64, 1), first);
        var second = ReserveCounts.refill(0, first.reserve(), 64);
        assertEquals(new ReserveCounts.Split(1, 0), second);
        assertEquals(129, 64L + first.visible() + ReserveCounts.total(second.visible(), second.reserve()));
    }

    @Test void refillHonorsTheActualStackLimitWithoutShrinkingOverfilledInputs() {
        assertEquals(new ReserveCounts.Split(16, 16), ReserveCounts.refill(0, 32, 16));
        assertEquals(new ReserveCounts.Split(16, 4), ReserveCounts.refill(10, 10, 16));
        assertEquals(new ReserveCounts.Split(17, 10), ReserveCounts.refill(17, 10, 16));
    }

    @Test void mergedVisibleCapacityCountsAndOverflowDoesNotDebitTheSupplier() {
        assertEquals(new ReserveCounts.Split(4, 0), ReserveCounts.merge(2, 0, 64, 1, 2));
        assertEquals(new ReserveCounts.Split(16, 10), ReserveCounts.merge(3, 7, 16, 10, 16));
        assertNull(ReserveCounts.merge(3, 7, 16, 10, 17));
        assertNull(ReserveCounts.merge(3, 7, 16, 10, Long.MAX_VALUE));
        assertEquals(new ReserveCounts.Split(64, Integer.MAX_VALUE),
                ReserveCounts.merge(63, Integer.MAX_VALUE, 64, Integer.MAX_VALUE, 1));
        assertNull(ReserveCounts.merge(63, Integer.MAX_VALUE, 64, Integer.MAX_VALUE, 2));
    }

    @Test void savedIntReserveDoesNotWrapAtThePolicyCap() {
        assertEquals(0, ReserveCounts.loadedReserve(true, -1));
        assertEquals(0, ReserveCounts.loadedReserve(true, 0));
        assertEquals(0, ReserveCounts.loadedReserve(false, 90));
        assertEquals(Integer.MAX_VALUE, ReserveCounts.loadedReserve(true, Integer.MAX_VALUE));
        assertEquals((long) Integer.MAX_VALUE + 64, ReserveCounts.total(64, Integer.MAX_VALUE));
    }
}
