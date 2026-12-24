package com.jeffyjamzhd.jeffybackpacks.mixin;

import com.jeffyjamzhd.jeffybackpacks.api.impl.IInventoryPlayer;
import com.jeffyjamzhd.jeffybackpacks.item.ItemWithInventory;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.InventoryPlayer;
import net.minecraft.src.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryPlayer.class)
public abstract class InventoryPlayerMixin implements IInventoryPlayer {
    @Shadow public abstract boolean addItemStackToInventory(ItemStack par1ItemStack);
    @Shadow public abstract ItemStack armorItemInSlot(int par1);
    @Shadow protected abstract void triggerItemAchievement(ItemStack stack);
    @Shadow public EntityPlayer player;

    @Inject(method = "onInventoryChanged", at = @At("TAIL"))
    private void updatePlayerBackpackItemCount(CallbackInfo ci) {
        player.jbp$updateBackpackItemCount((InventoryPlayer) (Object) this);
    }

    @Unique
    private boolean putStackInBackpack(ItemWithInventory inv, ItemStack backpack, ItemStack stack) {
        int currentStackSize = stack.stackSize;
        stack.stackSize = inv.putStackInInventory(backpack, stack, player, player.getEntityWorld());

        if (stack.stackSize != currentStackSize) {
            this.triggerItemAchievement(stack);
            return true;
        }
        return false;
    }

    /**
     * Handle world pickups directly rather than injecting into the internals of
     * addItemStackToInventory, which delegates to a new overload in BTW CE 3.1.1.
     */
    @Override
    public boolean jbp$addStackFromWorld(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) {
            return false;
        }

        ItemStack backpack = armorItemInSlot(2);
        if (backpack == null || !(backpack.getItem() instanceof ItemWithInventory inv)) {
            return this.addItemStackToInventory(stack);
        }

        // Matching filtered bags have priority over the normal inventory.
        // If the bag accepts nothing, fall back to the normal inventory.
        if (inv.hasFilterTag(backpack)) {
            if (inv.stackMatchesFilter(backpack, stack)
                    && putStackInBackpack(inv, backpack, stack)) {
                return true;
            }
            return this.addItemStackToInventory(stack);
        }

        // Unfiltered bags are overflow storage.
        if (this.addItemStackToInventory(stack) || stack.stackSize <= 0) {
            return true;
        }

        return putStackInBackpack(inv, backpack, stack);
    }
}
