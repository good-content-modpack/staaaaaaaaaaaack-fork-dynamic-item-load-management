package me.frankv.staaaaaaaaaaaack.mixin;

import me.frankv.staaaaaaaaaaaack.Staaaaaaaaaaaack;
import me.frankv.staaaaaaaaaaaack.ItemLoad;
import me.frankv.staaaaaaaaaaaack.ReserveCounts;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.ParametersAreNonnullByDefault;

import static me.frankv.staaaaaaaaaaaack.StxckUtil.*;

@ParametersAreNonnullByDefault
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin extends Entity {
    @Unique
    private static final EntityDataAccessor<Integer> STXCK_DATA_EXTRA_ITEM_COUNT;

    @Unique private long dilm$start;

    @Inject(method = "tick", at = @At("HEAD"))
    private void dilm$begin(CallbackInfo ci) {
        if (!level().isClientSide) dilm$start = System.nanoTime();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void dilm$end(CallbackInfo ci) {
        if (!level().isClientSide) ItemLoad.measured(System.nanoTime() - dilm$start);
    }


    static {
        STXCK_DATA_EXTRA_ITEM_COUNT = SynchedEntityData.defineId(ItemEntityMixin.class, EntityDataSerializers.INT);
        setDataExtraItemCount(STXCK_DATA_EXTRA_ITEM_COUNT);
    }

    public ItemEntityMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }


    @Inject(
            method = "<init>(Lnet/minecraft/world/entity/item/ItemEntity;)V",
            at = @At("RETURN")
    )
    private void constructorSetExtraCountInject(ItemEntity itemEntity, CallbackInfo ci) {
        setExtraItemCount(getThis(), getExtraItemCount(itemEntity));
    }

    @Inject(
            method = "<init>(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;DDD)V",
            at = @At("RETURN")
    )
    private void constructorSetExtraCountInject(CallbackInfo ci) {
        setExtraItemCount(getThis(), 0);
    }

    @Inject(method = "defineSynchedData", at = @At("RETURN"))
    private void defineSynchedDataForExtraItemCount(CallbackInfo ci) {
        getThis().getEntityData().define(STXCK_DATA_EXTRA_ITEM_COUNT, 0);
    }

    @Inject(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;tick()V",
                    shift = At.Shift.AFTER
            )
    )
    private void tickInject(CallbackInfo ci) {
        if (level() instanceof ServerLevel) refillItemStack(getThis());
    }

    @Inject(method = "tick", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/entity/item/ItemEntity;age:I", opcode = Opcodes.GETFIELD, ordinal = 0))
    private void governExpiryAfterMotion(CallbackInfo ci) {
        if (level() instanceof ServerLevel server && getThis().isAlive()) ItemLoad.beforeAge(getThis(), server);
    }

    @Inject(method = "isMergable", at = @At("HEAD"), cancellable = true)
    private void replaceIsMergable(CallbackInfoReturnable<Boolean> cir) {
        var self = getThis();
        cir.setReturnValue(ItemLoad.canMerge(self) && isMergable(self)
                && !isBlackListItem(self.getItem()) && getExtraItemCount(self) <= Staaaaaaaaaaaack.commonConfig.getMaxSize());
    }

    @Inject(method = "tryToMerge", at = @At("HEAD"), cancellable = true)
    private void replaceTryToMerge(ItemEntity itemEntity1, CallbackInfo ci) {
        var self = getThis();
        if (ItemLoad.canMerge(self) && ItemLoad.canMerge(itemEntity1)) tryToMerge(self, itemEntity1);
        ci.cancel();
    }

    @ModifyArg(
            method = "mergeWithNeighbours",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
            ),
            index = 1
    )
    private AABB mergeWithNeighbours(AABB uwu) {
        var h = Staaaaaaaaaaaack.commonConfig.getMaxMergeDistanceHorizontal();
        var v = Staaaaaaaaaaaack.commonConfig.getMaxMergeDistanceVertical();
        return getThis().getBoundingBox().inflate(h, v, h);
    }

    @Inject(
            method = "addAdditionalSaveData",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z")
    )
    private void saveExtraItemCount(CompoundTag compoundTag, CallbackInfo ci) {
        var extraCount = getExtraItemCount(getThis());
        if (extraCount > 0) {
            compoundTag.putInt(EXTRA_ITEM_COUNT_TAG, extraCount);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void readExtraItemCount(CompoundTag compoundTag, CallbackInfo ci) {
        // Loading without the key must not retain an earlier reserve. Do not
        // coerce a wider numeric tag or clamp valid old piles to today's cap.
        int saved = compoundTag.contains(EXTRA_ITEM_COUNT_TAG, Tag.TAG_INT) ? compoundTag.getInt(EXTRA_ITEM_COUNT_TAG) : 0;
        setExtraItemCount(getThis(), ReserveCounts.loadedReserve(!getThis().getItem().isEmpty(), saved));
    }

    @Redirect(method = "playerTouch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;add(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean syncPartialPickup(Inventory inventory, ItemStack stack) {
        int before = stack.getCount();
        boolean accepted = inventory.add(stack);
        var self = getThis();
        if (!stack.isEmpty() && stack.getCount() < before && self.getItem() == stack) self.setItem(stack.copy());
        return accepted;
    }

    @Redirect(method = "playerTouch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/item/ItemEntity;discard()V"))
    private void finishPlayerPickup(ItemEntity self) {
        // Vanilla consumed its visible alias. A pickup callback may already
        // have installed a new stack; do not discard that replacement.
        if (self.getItem().isEmpty() && !refillAfterPickup(self)) self.discard();
    }

    private ItemEntity getThis() {
        return (ItemEntity) (Object) this;
    }

}
