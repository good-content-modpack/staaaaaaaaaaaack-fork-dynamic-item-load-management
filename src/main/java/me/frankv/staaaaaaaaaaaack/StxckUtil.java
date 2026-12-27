package me.frankv.staaaaaaaaaaaack;

import me.frankv.staaaaaaaaaaaack.mixin.ItemEntityAccessor;
import me.frankv.staaaaaaaaaaaack.mixin.ItemStackAccessor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Objects;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.Supplier;

public class StxckUtil {
    public static final String EXTRA_ITEM_COUNT_TAG = "StxckExtraItemCount";
    private static EntityDataAccessor<Integer> DATA_EXTRA_ITEM_COUNT;

    public static BiPredicate<ItemStack, ItemStack> areMergableReplacementPredicate;


    public static void setDataExtraItemCount(EntityDataAccessor<Integer> entityDataAccessor) {
        if (DATA_EXTRA_ITEM_COUNT != null) return;
        DATA_EXTRA_ITEM_COUNT = entityDataAccessor;
    }

    public static void refillItemStack(ItemEntity entity) {
        var stack = entity.getItem();
        if (stack.isEmpty() || getExtraItemCount(entity) <= 0) return;
        var split = ReserveCounts.refill(stack.getCount(), getExtraItemCount(entity), stack.getMaxStackSize());
        if (split.visible() != stack.getCount()) installSplit(entity, stack, split);
    }

    /** Called only at a specific native player/hopper pickup discard site. */
    public static boolean refillAfterPickup(ItemEntity entity) {
        int reserve = getExtraItemCount(entity);
        if (entity.level().isClientSide || reserve <= 0) return false;
        var stack = entity.getItem();
        if (stack.isEmpty()) {
            // Inventory.add mutates the entity's visible stack down to zero.
            // Copy its persistent item/capability data without reviving that
            // alias: vanilla still writes the picked-up count into it.
            var item = ((ItemStackAccessor) (Object) stack).accessItem();
            if (item == null || item == Items.AIR) return false;
            var saved = stack.save(new CompoundTag());
            saved.putString("id", BuiltInRegistries.ITEM.getKey(item).toString());
            saved.putByte("Count", (byte) 1);
            stack = ItemStack.of(saved);
        }
        if (stack.isEmpty()) return false;
        var split = ReserveCounts.refill(0, reserve, stack.getMaxStackSize());
        return split.visible() > 0 && installSplit(entity, stack, split);
    }

    private static boolean installSplit(ItemEntity entity, ItemStack template, ReserveCounts.Split split) {
        var replacement = template.copyWithCount(split.visible());
        if (replacement.isEmpty()) return false;
        entity.setItem(replacement);
        if (!ItemStack.matches(entity.getItem(), replacement)) return false;
        setExtraItemCount(entity, split.reserve());
        return true;
    }

    private static ReserveCounts.Split mergedSplit(ItemEntity consumer, ItemEntity supplier) {
        var stack = consumer.getItem();
        return ReserveCounts.merge(stack.getCount(), getExtraItemCount(consumer), stack.getMaxStackSize(),
                Staaaaaaaaaaaack.commonConfig.getMaxSize(), getTotalCount(supplier));
    }

    public static boolean areMergable(ItemEntity itemEntity, ItemEntity itemEntity1) {
        if (itemEntity == itemEntity1 || itemEntity.getItem().isEmpty() || itemEntity1.getItem().isEmpty()
                || !Objects.equals(((ItemEntityAccessor) itemEntity).dilm$getTarget(),
                                   ((ItemEntityAccessor) itemEntity1).dilm$getTarget())
                || (mergedSplit(itemEntity, itemEntity1) == null && mergedSplit(itemEntity1, itemEntity) == null)) {
            return false;
        }

        var itemStack = itemEntity.getItem();
        var itemStack1 = itemEntity1.getItem();
        if (areMergableReplacementPredicate != null) {
            return areMergableReplacementPredicate.test(itemStack, itemStack1);
        }

        if (!itemStack1.is(itemStack.getItem())) {
            return false;
        }
        if (itemStack1.hasTag() ^ itemStack.hasTag()) {
            return false;
        }
        return !itemStack1.hasTag() || Objects.equals(itemStack1.getTag(), itemStack.getTag());
    }

    public static boolean isMergable(ItemEntity entity) {
        var accessor = (ItemEntityAccessor) entity;
        var pickupDelay = accessor.getPickupDelay();
        var age = accessor.getAge();
        return entity.isAlive() && pickupDelay != 32767 && age != -32768 && age < 6000;
    }

    public static Supplier<Optional<String>> getOverlayTextSupplier(ItemEntity entity) {
        boolean alwaysShowItemCount = Staaaaaaaaaaaack.clientConfig.isAlwaysShowItemCount();

        return switch(Staaaaaaaaaaaack.clientConfig.getOverlayDisplayMode()) {
            case ITEM_COUNT -> () -> StxckUtil.getTotalCountOverlayText(entity, alwaysShowItemCount);
            case STACK_COUNT -> () -> {
                var maxStackSize = entity.getItem().getMaxStackSize();
                var total = getTotalCount(entity);
                if (maxStackSize <= 0 || total <= 0) return Optional.empty();
                long stackCount = (total + maxStackSize - 1) / maxStackSize;
                var show = stackCount > 1 || alwaysShowItemCount;
                return show ? Optional.of(String.format("%dx", stackCount)) : Optional.empty();
            };
        };
    }

    private static Optional<String> getTotalCountOverlayText(ItemEntity entity, boolean alwaysShowItemCount) {
        var total = getTotalCount(entity);

        if (total >= 1_000_000_000) {
            return Optional.of(String.format("%.3fB", total/1_000_000_000f));
        }
        if (total >= 1_000_000) {
            return Optional.of(String.format("%.2fM", total/1_000_000f));
        }
        if (total >= 10_000) {
            return Optional.of(String.format("%.1fK", total/1_000f));
        }
        if (alwaysShowItemCount || total > entity.getItem().getMaxStackSize()) {
            return Optional.of(String.valueOf(total));
        }
        return Optional.empty();
    }

    public static long getTotalCount(ItemEntity entity) {
        return ReserveCounts.total(entity.getItem().getCount(), getExtraItemCount(entity));
    }

    public static int getExtraItemCount(ItemEntity entity) {
        return entity.getEntityData().get(DATA_EXTRA_ITEM_COUNT);
    }

    public static void setExtraItemCount(ItemEntity entity, int count) {
        entity.getEntityData().set(DATA_EXTRA_ITEM_COUNT, count);
    }

    public static void tryToMerge(ItemEntity first, ItemEntity second) {
        if (!first.isAlive() || !second.isAlive() || !Objects.equals(first.getOwner(), second.getOwner())
                || !areMergable(first, second)) return;
        ItemEntity consumer = getTotalCount(second) < getTotalCount(first) ? first : second;
        ItemEntity supplier = consumer == first ? second : first;
        var split = mergedSplit(consumer, supplier);
        if (split == null) {
            split = mergedSplit(supplier, consumer);
            if (split == null) return;
            ItemEntity preferred = consumer;
            consumer = supplier;
            supplier = preferred;
        }
        if (!installSplit(consumer, consumer.getItem(), split)) return;

        var consumerAccessor = (ItemEntityAccessor) consumer;
        var supplierAccessor = (ItemEntityAccessor) supplier;
        consumerAccessor.setPickupDelay(Math.max(consumerAccessor.getPickupDelay(), supplierAccessor.getPickupDelay()));
        consumerAccessor.setAge(Math.min(consumerAccessor.getAge(), supplierAccessor.getAge()));
        setExtraItemCount(supplier, 0);
        supplier.setItem(ItemStack.EMPTY);
        supplier.discard();
        ItemLoad.merged();
    }

    public static boolean isBlackListItem(ItemStack itemStack) {
        if (!Staaaaaaaaaaaack.commonConfig.isEnableForUnstackableItem() && itemStack.getMaxStackSize() == 1) {
            return true;
        }

        return itemStack.is(Staaaaaaaaaaaack.BLACK_LIST_TAG)
                || Staaaaaaaaaaaack.getItemBlackList().contains(itemStack.getItem());
    }
}
