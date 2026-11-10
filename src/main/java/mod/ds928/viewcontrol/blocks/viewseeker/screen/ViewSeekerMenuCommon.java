package mod.ds928.viewcontrol.blocks.viewseeker.screen;

import com.simibubi.create.foundation.gui.menu.GhostItemMenu;
import mod.ds928.viewcontrol.ViewControl;
import mod.ds928.viewcontrol.blocks.viewseeker.ViewSeekerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import java.util.Objects;

public class ViewSeekerMenuCommon extends GhostItemMenu<ViewSeekerBlockEntity> {
    public boolean slotsActive = false;

    public ViewSeekerMenuCommon(MenuType<?> type, int id, Inventory inv, RegistryFriendlyByteBuf extraData) {
        super(type, id, inv, extraData);
    }

    public ViewSeekerMenuCommon(final MenuType<?> type, final int id, final Inventory inv, final ViewSeekerBlockEntity be) {
        super(type, id, inv, be);
    }

    @Override
    protected ItemStackHandler createGhostInventory() {
        ViewControl.LOGGER.info("New Menu");
        ItemStackHandler x = new ItemStackHandler(ViewSeekerBlockEntity.LinkSlot.values().length * 2);
        for (ViewSeekerBlockEntity.LinkSlot slot : ViewSeekerBlockEntity.LinkSlot.values()) {
            x.setStackInSlot(slot.ordinal() * 2, this.contentHolder.getRedstoneLinks().get(slot).getFirstAsItemStack());
            x.setStackInSlot((slot.ordinal() * 2) + 1, this.contentHolder.getRedstoneLinks().get(slot).getSecondAsItemStack());
        }
        return x;
    }

    @Override
    protected ViewSeekerBlockEntity createOnClient(final RegistryFriendlyByteBuf extraData) {
        final ClientLevel world = Minecraft.getInstance().level;

        assert world != null;
        final BlockEntity blockEntity = world.getBlockEntity(extraData.readBlockPos());
        if (blockEntity instanceof final ViewSeekerBlockEntity linkedTypewriter) {
            linkedTypewriter.readClient(Objects.requireNonNull(extraData.readNbt()), extraData.registryAccess());
            return linkedTypewriter;
        }

        return null;
    }

    @Override
    protected void addSlots() {
        this.addPlayerSlots((16 * 2) - 200, 11 + (16 * 3));

        for(int j = 0; j < this.contentHolder.getRedstoneLinks().size(); j++) {
            for (int i = 0; i < 2; i++) {
                this.addSlot(new GhostSlotHandler(this.ghostInventory, j * 2 + i, 93 + (i * 18), -19 + (j * 34)));
            }
        }
    }


    @Override
    protected void addPlayerSlots(final int x, final int y) {
        for (int hotbarSlot = 0; hotbarSlot < 9; ++hotbarSlot) {
            this.addSlot(new PlayerSlot(this.playerInventory, hotbarSlot, x + hotbarSlot * 18, y + 58));
        }

        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new PlayerSlot(this.playerInventory, col + row * 9 + 9, x + col * 18, y + row * 18));
            }
        }
    }

    @Override
    protected void saveData(final ViewSeekerBlockEntity be) {}

    @Override
    protected boolean allowRepeats() {
        return false;
    }

    private class PlayerSlot extends Slot {
        public PlayerSlot(final Container pContainer, final int pIndex, final int pX, final int pY) {
            super(pContainer, pIndex, pX, pY);
        }

        @Override
        public boolean isActive() {
            return ViewSeekerMenuCommon.this.slotsActive;
        }
    }

    private class GhostSlotHandler extends SlotItemHandler {

        public GhostSlotHandler(final IItemHandler itemHandler, final int index, final int xPosition, final int yPosition) {
            super(itemHandler, index, xPosition, yPosition);
        }

        @Override
        public boolean isFake() {
            return true;
        }

        @Override
        public boolean isActive() {
            return ViewSeekerMenuCommon.this.slotsActive;
        }
    }
}
