package com.borya.inventory;

import com.borya.memory.BoryaLearning;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.Predicate;

public final class BoryaInventory implements Container {

    public static final int SIZE = 18;
    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return ContainerHelper.removeItem(this.items, slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        this.items.clear();
    }

    public int getUsedSlots() {
        int count = 0;
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public boolean isAlmostFull() {
        return getUsedSlots() >= SIZE - 3;
    }

    public ItemStack addItem(ItemStack incoming) {
        if (incoming.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = incoming.copy();

        for (int i = 0; i < SIZE; i++) {
            ItemStack slot = this.items.get(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, remaining)) {
                int space = Math.min(slot.getMaxStackSize(), this.getMaxStackSize()) - slot.getCount();
                if (space > 0) {
                    int move = Math.min(space, remaining.getCount());
                    slot.grow(move);
                    remaining.shrink(move);
                    if (remaining.isEmpty()) {
                        return ItemStack.EMPTY;
                    }
                }
            }
        }

        for (int i = 0; i < SIZE; i++) {
            if (this.items.get(i).isEmpty()) {
                int move = Math.min(remaining.getMaxStackSize(), remaining.getCount());
                this.items.set(i, remaining.copyWithCount(move));
                remaining.shrink(move);
                if (remaining.isEmpty()) {
                    return ItemStack.EMPTY;
                }
            }
        }

        return remaining;
    }

    public int countItem(Item item) {
        int total = 0;
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty() && stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public int countMatching(Predicate<ItemStack> predicate) {
        int total = 0;
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty() && predicate.test(stack)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public boolean consumeItem(Item item, int count) {
        if (countItem(item) < count) {
            return false;
        }
        int left = count;
        for (int i = 0; i < SIZE && left > 0; i++) {
            ItemStack stack = this.items.get(i);
            if (!stack.isEmpty() && stack.is(item)) {
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
                if (stack.isEmpty()) {
                    this.items.set(i, ItemStack.EMPTY);
                }
            }
        }
        return true;
    }

    public int findBestFoodSlot(BoryaLearning learning) {
        int bestSlot = -1;
        double bestScore = -1.0D;
        for (int i = 0; i < SIZE; i++) {
            ItemStack stack = this.items.get(i);
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (!stack.isEmpty() && food != null) {
                String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                double pref = learning != null ? learning.getFoodPreference(id) : 1.0D;
                double score = food.nutrition() * pref;
                if (score > bestScore) {
                    bestScore = score;
                    bestSlot = i;
                }
            }
        }
        return bestSlot;
    }

    public int findFirstSlot(Predicate<ItemStack> predicate) {
        for (int i = 0; i < SIZE; i++) {
            ItemStack stack = this.items.get(i);
            if (!stack.isEmpty() && predicate.test(stack)) {
                return i;
            }
        }
        return -1;
    }

    public boolean hasPickaxe() {
        return findFirstSlot(s -> s.is(ItemTags.PICKAXES)) >= 0;
    }

    public boolean hasAxe() {
        return findFirstSlot(s -> s.is(ItemTags.AXES)) >= 0;
    }

    public boolean hasWeapon() {
        return findFirstSlot(s -> s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES)) >= 0;
    }

    public boolean hasSeeds() {
        return findFirstSlot(s -> s.is(Items.WHEAT_SEEDS) || s.is(Items.CARROT)
                || s.is(Items.POTATO) || s.is(Items.BEETROOT_SEEDS)) >= 0;
    }

    public boolean hasAnimalFeed() {
        return findFirstSlot(s -> s.is(Items.WHEAT) || s.is(Items.CARROT)
                || s.is(Items.POTATO) || s.is(Items.WHEAT_SEEDS)) >= 0;
    }

    public void save(ValueOutput output) {
        ContainerHelper.saveAllItems(output, this.items);
    }

    public void load(ValueInput input) {
        this.items.clear();
        ContainerHelper.loadAllItems(input, this.items);
    }
}
