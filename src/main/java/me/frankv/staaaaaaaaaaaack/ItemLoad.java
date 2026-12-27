package me.frankv.staaaaaaaaaaaack;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import me.frankv.staaaaaaaaaaaack.mixin.ItemEntityAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

/** Server thread only. No extra world scans, chunk tickets, saved governor state or client sampling. */
public final class ItemLoad {
    private static LoadPolicy policy = new LoadPolicy();
    private static final Map<ServerLevel, Long2IntOpenHashMap> counts = new IdentityHashMap<>();
    private static long start, itemTime;

    static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            start = System.nanoTime();
            itemTime = 0;
            counts.values().forEach(Long2IntOpenHashMap::clear);
        } else {
            policy.sample(System.nanoTime() - start, itemTime);
            if (!policy.merging()) counts.clear();
        }
    }

    static void unloaded(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) counts.remove(level);
    }

    static void stopped(ServerStoppedEvent event) {
        counts.clear();
        policy = new LoadPolicy();
    }

    public static void measured(long nanos) { itemTime += nanos; }
    static void merged() { policy.merged(); }

    public static boolean canMerge(ItemEntity drop) {
        return policy.merging() && drop.tickCount >= LoadPolicy.GRACE && ordinary(drop);
    }

    private static boolean ordinary(ItemEntity drop) {
        if (drop.getClass() != ItemEntity.class || drop.lifespan != LoadPolicy.NORMAL_LIFETIME) return false;
        var fields = (ItemEntityAccessor) drop;
        return fields.getPickupDelay() != Short.MAX_VALUE && fields.getAge() >= 0;
    }

    /** Called before vanilla increments age. Saturate instead of extending the saved lifespan or
     * overflowing the signed short Age tag. On release Forge still owns the actual expiry event. */
    public static void beforeAge(ItemEntity drop, ServerLevel level) {
        if (!ordinary(drop)) return;
        int density = 0;
        if (policy.merging()) {
            // Count only entities actually ticked here so far. No extrapolation from stack sizes.
            density = 1 + counts.computeIfAbsent(level, ignored -> new Long2IntOpenHashMap())
                    .addTo(drop.chunkPosition().toLong(), 1);
        }
        var fields = (ItemEntityAccessor) drop;
        if (fields.getAge() < LoadPolicy.NORMAL_LIFETIME - 1) return;
        // Piles' reserves can only be spent by real pickups, not natural expiry.
        if (drop.tickCount < LoadPolicy.GRACE || StxckUtil.getExtraItemCount(drop) > 0 || !policy.permitExpiry(density)) {
            fields.setAge(LoadPolicy.NORMAL_LIFETIME - 2);
        } else if (hasPartner(drop, level)) {
            policy.expiryVetoed();
            fields.setAge(LoadPolicy.NORMAL_LIFETIME - 2);
        }
    }

    // A new neighbour may have arrived since the last periodic check. At most one local
    // preflight per tick; let the normal merge pass choose which entity survives.
    private static boolean hasPartner(ItemEntity drop, ServerLevel level) {
        if (StxckUtil.isBlackListItem(drop.getItem())) return false;
        var config = Staaaaaaaaaaaack.commonConfig;
        double h = config.getMaxMergeDistanceHorizontal();
        var box = drop.getBoundingBox().inflate(h, config.getMaxMergeDistanceVertical(), h);
        return !level.getEntitiesOfClass(ItemEntity.class, box, other -> other != drop && other.isAlive()
                && canMerge(other) && StxckUtil.isMergable(other) && !StxckUtil.isBlackListItem(other.getItem())
                && java.util.Objects.equals(drop.getOwner(), other.getOwner())
                && StxckUtil.areMergable(drop, other)).isEmpty();
    }
}
