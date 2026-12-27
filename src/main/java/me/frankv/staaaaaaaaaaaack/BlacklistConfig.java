package me.frankv.staaaaaaaaaaaack;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntConsumer;
import net.minecraft.resources.ResourceLocation;

final class BlacklistConfig {
    private BlacklistConfig() {}

    static <T> Set<T> resolve(List<? extends String> entries, Function<ResourceLocation, T> lookup, IntConsumer warn) {
        Set<T> result = new HashSet<>();
        int invalid = 0;
        for (String entry : entries) {
            ResourceLocation id = entry == null ? null : ResourceLocation.tryParse(entry);
            T item = id == null || id.getPath().isEmpty() ? null : lookup.apply(id);
            if (item == null) invalid++;
            else result.add(item);
        }
        if (invalid > 0) warn.accept(invalid);
        return Set.copyOf(result);
    }
}
