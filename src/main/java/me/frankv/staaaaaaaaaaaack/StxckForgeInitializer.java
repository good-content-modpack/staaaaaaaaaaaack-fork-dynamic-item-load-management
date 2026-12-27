package me.frankv.staaaaaaaaaaaack;

import com.mojang.logging.LogUtils;
import me.frankv.staaaaaaaaaaaack.config.StxckForgeClientConfig;
import me.frankv.staaaaaaaaaaaack.config.StxckForgeCommonConfig;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;


@Mod(Staaaaaaaaaaaack.MODID)
public class StxckForgeInitializer {
    public StxckForgeInitializer() {
        var eventBus = MinecraftForge.EVENT_BUS;
        eventBus.addListener(ItemLoad::serverTick);
        eventBus.addListener(ItemLoad::unloaded);
        eventBus.addListener(ItemLoad::stopped);

        initConfigs();
        replaceAreMergePredicate();
    }

    private void initConfigs() {
        var clientConfig = new ForgeConfigSpec.Builder().configure(StxckForgeClientConfig::new);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, clientConfig.getRight());
        Staaaaaaaaaaaack.clientConfig = clientConfig.getLeft();

        var commonConfig = new ForgeConfigSpec.Builder().configure(StxckForgeCommonConfig::new);
        Staaaaaaaaaaaack.commonConfig = commonConfig.getLeft();
        var spec = commonConfig.getRight();
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener((ModConfigEvent.Loading event) -> refreshBlacklist(event.getConfig(), spec));
        modBus.addListener((ModConfigEvent.Reloading event) -> refreshBlacklist(event.getConfig(), spec));
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, spec);
    }

    private static void refreshBlacklist(ModConfig config, ForgeConfigSpec spec) {
        if (config.getType() != ModConfig.Type.COMMON || config.getSpec() != spec) return;
        Staaaaaaaaaaaack.reloadItemBlackList(id -> ForgeRegistries.ITEMS.containsKey(id) ? ForgeRegistries.ITEMS.getValue(id) : null,
                count -> LogUtils.getLogger().warn("Ignoring {} invalid or unregistered item IDs in the item merge blacklist", count));
    }

    private void replaceAreMergePredicate() {
        StxckUtil.areMergableReplacementPredicate = (a, b) -> {
            if (!a.is(b.getItem())) {
                return false;
            } else if (a.hasTag() ^ b.hasTag()) {
                return false;
            } else if (!b.areCapsCompatible(a)) {
                return false;
            } else {
                return !a.hasTag() || a.getTag().equals(b.getTag());
            }
        };
    }

}
