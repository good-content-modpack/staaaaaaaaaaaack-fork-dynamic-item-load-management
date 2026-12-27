package me.frankv.staaaaaaaaaaaack.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;


@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {

    @Redirect(method = "handleTakeItemEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private void shrinkVisiblePickup(ItemStack stack, int count) {
        // Never let a pickup animation make a local item empty. Extra-count
        // metadata can arrive after a merge and pickup in the same server tick.
        if (count < stack.getCount()) stack.shrink(count);
    }

    @Redirect(
            method = "handleTakeItemEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientLevel;removeEntity(ILnet/minecraft/world/entity/Entity$RemovalReason;)V",
                    ordinal = 0
            )
    )
    private void handleRemoveItemEntity(ClientLevel instance, int entityId, Entity.RemovalReason reason) {
        // This is the take animation's predicted removal, not the server's
        // authoritative RemoveEntities packet. Keep the tracked ID so that a
        // server refill can arrive through SynchedEntityData; invent no items.
        if (instance.getEntity(entityId) instanceof ItemEntity) return;
        instance.removeEntity(entityId, reason);
    }
}
