package me.frankv.staaaaaaaaaaaack;


import me.frankv.staaaaaaaaaaaack.config.StxckClientConfig;
import me.frankv.staaaaaaaaaaaack.config.StxckCommonConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.Set;
import java.util.function.Function;
import java.util.function.IntConsumer;

public class Staaaaaaaaaaaack {
    public static final String MODID = "staaaaaaaaaaaack";

    public static final TagKey<Item> BLACK_LIST_TAG = TagKey.create(Registries.ITEM, new ResourceLocation(MODID, "blacklist"));
    private static volatile Set<Item> itemBlackList = Set.of();

    public static StxckCommonConfig commonConfig;
    public static StxckClientConfig clientConfig;

    static void reloadItemBlackList(Function<ResourceLocation, Item> lookup, IntConsumer warn) {
        itemBlackList = BlacklistConfig.resolve(commonConfig.getItemBlackList(), lookup, warn);
    }

    public static Set<Item> getItemBlackList() {
        return itemBlackList;
    }
}
