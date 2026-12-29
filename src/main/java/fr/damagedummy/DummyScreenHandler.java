package fr.damagedummy;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

public class DummyScreenHandler extends ScreenHandler {
    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
        EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };
    public final DummyEntity dummy;

    /** Constructeur client. */
    public DummyScreenHandler(int syncId, PlayerInventory inventory, Integer entityId) {
        this(syncId, inventory, (DummyEntity) inventory.player.getWorld().getEntityById(entityId));
    }

    public DummyScreenHandler(int syncId, PlayerInventory inventory, DummyEntity dummy) {
        super(DamageDummyMod.SCREEN, syncId);
        this.dummy = dummy;
        Inventory equipment = new Equipment(dummy);
        for (int i = 0; i < SLOTS.length; i++) {
            EquipmentSlot type = SLOTS[i];
            addSlot(new Slot(equipment, i, 8, 18 + i * 18 + (i >= 4 ? 2 : 0)) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return type.getType() == EquipmentSlot.Type.HAND || dummy.getPreferredEquipmentSlot(stack) == type;
                }

                @Override
                public int getMaxItemCount() {
                    return type.getType() == EquipmentSlot.Type.HAND ? 64 : 1;
                }
            });
        }
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
        for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col, 8 + col * 18, 198));
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (id == 0) dummy.revive();
        else if (id == 1) {
            dummy.revive();
            dummy.resetStats();
        } else return false;
        return true;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack().copy();
        ItemStack original = stack.copy();
        if (index < 6) {
            if (!insertItem(stack, 6, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            EquipmentSlot wanted = dummy.getPreferredEquipmentSlot(stack);
            int target = -1;
            for (int i = 0; i < 6; i++) if (SLOTS[i] == wanted) target = i;
            // Armes et outils : main principale
            if (wanted == EquipmentSlot.MAINHAND) target = 4;
            if (target < 0 || !insertItem(stack, target, target + 1, false)) return ItemStack.EMPTY;
        }
        slot.setStack(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return original;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return dummy != null && !dummy.isRemoved() && player.squaredDistanceTo(dummy) < 64;
    }

    /** Vue « inventaire » sur les emplacements du mannequin. */
    private record Equipment(DummyEntity dummy) implements Inventory {
        @Override public int size() { return SLOTS.length; }
        @Override public boolean isEmpty() {
            for (EquipmentSlot s : SLOTS) if (!dummy.getEquippedStack(s).isEmpty()) return false;
            return true;
        }
        @Override public ItemStack getStack(int i) { return dummy.getEquippedStack(SLOTS[i]); }
        @Override public ItemStack removeStack(int i, int amount) {
            ItemStack rest = getStack(i).copy();
            ItemStack taken = rest.split(amount);
            dummy.equipStack(SLOTS[i], rest.isEmpty() ? ItemStack.EMPTY : rest);
            return taken;
        }
        @Override public ItemStack removeStack(int i) {
            ItemStack taken = getStack(i);
            dummy.equipStack(SLOTS[i], ItemStack.EMPTY);
            return taken;
        }
        @Override public void setStack(int i, ItemStack stack) { dummy.equipStack(SLOTS[i], stack); }
        @Override public void markDirty() { }
        @Override public boolean canPlayerUse(PlayerEntity player) { return true; }
        @Override public void clear() {
            for (EquipmentSlot s : SLOTS) dummy.equipStack(s, ItemStack.EMPTY);
        }
    }
}
