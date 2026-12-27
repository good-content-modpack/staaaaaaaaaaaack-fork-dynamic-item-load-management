package me.frankv.staaaaaaaaaaaack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BlacklistConfigTest {
    @Test void validEntriesSurviveMalformedAndUnknownIdsAndReplacementDropsOldExclusions() {
        var items = Map.of(new ResourceLocation("minecraft:stick"), "stick",
                new ResourceLocation("minecraft:coal"), "coal");
        var warningCounts = new ArrayList<Integer>();
        var first = BlacklistConfig.resolve(
                List.of("minecraft:stick", "Not valid!", "minecraft:unknown", "minecraft:stick"), items::get, warningCounts::add);
        assertEquals(List.of(2), warningCounts);
        assertEquals(Set.of("stick"), first);
        assertThrows(UnsupportedOperationException.class, () -> first.add("foreign"));
        assertEquals(Set.of("coal"), BlacklistConfig.resolve(List.of("coal"), items::get, warningCounts::add));
        assertEquals(List.of(2), warningCounts);
    }
}
