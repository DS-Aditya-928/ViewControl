package mod.ds928.viewcontrol.blocks.viewseeker.screen;

import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler;
import com.simibubi.create.foundation.gui.menu.AbstractSimiContainerScreen;
//import dev.simulated_team.simulated.index.SimGUITextures;
import mod.ds928.viewcontrol.ViewControl;
import mod.ds928.viewcontrol.blocks.viewseeker.IntegratedLink;
import mod.ds928.viewcontrol.blocks.viewseeker.ViewSeekerBlockEntity;
import mod.ds928.viewcontrol.blocks.viewseeker.network.ViewSeekerLinksSyncPacket;
import mod.ds928.viewcontrol.collections.SimGUITextures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Objects;

public class ViewSeekerScreen extends AbstractSimiContainerScreen<ViewSeekerMenuCommon> {
    //private final List<IntegratedLink> originalEntries;

    //public static final SimGUITextures MODIFICATION_MENU = SimGUITextures.LINKED_TYPEWRITER_KEY_MODIFICATION_MENU;
    //public static final SimGUITextures MODIFICATION_ENTRY = SimGUITextures.LINKED_TYPEWRITER_BIND;
    public static final SimGUITextures VIEWSEEKER_GUI = SimGUITextures.VIEWSEEKER_GUI;
    public EnumMap<ViewSeekerBlockEntity.LinkSlot, PsuedoKeyboardEntry> psuedoEntries = new EnumMap<>(ViewSeekerBlockEntity.LinkSlot.class);

    //public IconButton confirmationWidget;
    //public ConfirmationWidgetBase cancelEntryWidget;
    private EditBox deadzoneBox;

    public ViewSeekerScreen(ViewSeekerMenuCommon menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float v, int i, int i1)
    {
        VIEWSEEKER_GUI.render(guiGraphics, this.getCenterWidth(), this.getCenterHeight() - 50);
        this.renderPlayerInventory(guiGraphics, this.getCenterWidth() - 180 - 4 + 8, this.getCenterHeight() - 40 + (18 * 4) + 9);
    }

    @Override
    public void render(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        //this.confirmationWidget.render(guiGraphics, mouseX, mouseY, partialTicks);
        //this.cancelEntryWidget.render(guiGraphics, mouseX, mouseY, partialTicks);
        this.deadzoneBox.render(guiGraphics, mouseX, mouseY, partialTicks);
    }

    @Override
    public void init() {
        super.init();
        /*
        this.cancelEntryWidget = new ConfirmationWidgetBase(0, 0, AllIcons.I_TRASH)
                .withMessage(SimLang.translate("linked_typewriter.delete.key").component())
                .withCallback(this::finishWithoutEntry);

        this.confirmationWidget = new IconButton(0, 0, AllIcons.I_CONFIRM).withCallback(() -> {
            for (PsuedoKeyboardEntry entry : this.psuedoEntries) {
                entry.finishModifications();
            }
        });

         */

        this.deadzoneBox = new EditBox(
                Minecraft.getInstance().font,
                10,
                10,
                20,
                10,
                Component.literal("Default text or placeholder")
        );
        this.deadzoneBox.setMaxLength(32);
        this.deadzoneBox.setValue("hbsdhfguhgsuyduygu");
        this.deadzoneBox.setResponder(newValue -> {
            ViewControl.LOGGER.info("New text box value {}", newValue );
        });
        this.addWidget(this.deadzoneBox);
        this.startModifying(this.menu.contentHolder.getRedstoneLinks());
    }

    @Override
    public void onClose() {
        EnumMap<ViewSeekerBlockEntity.LinkSlot, IntegratedLink> updatedLinks = new EnumMap<>(ViewSeekerBlockEntity.LinkSlot.class);

        for (ViewSeekerBlockEntity.LinkSlot slot : ViewSeekerBlockEntity.LinkSlot.values()) {
            IntegratedLink updatedLink = this.psuedoEntries.get(slot).finishModifications();
            updatedLinks.put(slot, updatedLink);
            ViewControl.LOGGER.info("Updated Freq {} {}", this.psuedoEntries.get(slot).first, this.psuedoEntries.get(slot).second);
        }
        ViewControl.LOGGER.info("Closed {} ", updatedLinks.keySet());

        this.menu.contentHolder.updateLinks(updatedLinks);
        PacketDistributor.sendToServer(
                new ViewSeekerLinksSyncPacket(this.menu.contentHolder.getBlockPos(), updatedLinks)
        );
        super.onClose();
    }

    public void startModifying(EnumMap<ViewSeekerBlockEntity.LinkSlot, IntegratedLink> toModify) {
        this.psuedoEntries.clear();
        final ViewSeekerMenuCommon menu = this.getMenu();
        menu.slotsActive = true;

        for (ViewSeekerBlockEntity.LinkSlot slot : ViewSeekerBlockEntity.LinkSlot.values()) {
            PsuedoKeyboardEntry psuedoEntry = new PsuedoKeyboardEntry(slot.ordinal());

            IntegratedLink original = toModify.get(slot);
            if(original != null)
            {
                psuedoEntry.linkID(original.linkID)
                        .first(original.getFirst())
                        .second(original.getSecond());
            } else {
                psuedoEntry.first = RedstoneLinkNetworkHandler.Frequency.EMPTY;
                psuedoEntry.second = RedstoneLinkNetworkHandler.Frequency.EMPTY;
            }

            this.psuedoEntries.put(slot, psuedoEntry);

            ItemStack first = psuedoEntry.first.getStack();
            ItemStack second = psuedoEntry.second.getStack();

            // Each entry takes 2 slots in the ghost inventory
            menu.ghostInventory.setStackInSlot(slot.ordinal() * 2, first);
            menu.ghostInventory.setStackInSlot(slot.ordinal() * 2 + 1, second);
        }
    }

    public int getCenterWidth() {
        return this.leftPos;
    }

    public int getCenterHeight() {
        return this.topPos;
    }


    /*
    public void disable() {
        final ViewSeekerMenuCommon menu = this.getMenu();
        this.psuedoEntries.clear();

        menu.slotsActive = false;
        for (int i = 0; i < this.numEntries * 2; i++) {
            menu.ghostInventory.setStackInSlot(i, ItemStack.EMPTY);
        }
    }
     */

    public class PsuedoKeyboardEntry {
        public final int index;
        public String linkID = "";
        public RedstoneLinkNetworkHandler.Frequency first;
        public RedstoneLinkNetworkHandler.Frequency second;

        public PsuedoKeyboardEntry(int index) {
            this.index = index;
        }

        public PsuedoKeyboardEntry linkID(final String linkID) {
            this.linkID = linkID;
            return this;
        }

        public PsuedoKeyboardEntry first(final RedstoneLinkNetworkHandler.Frequency newFrequency) {
            this.first = newFrequency;
            return this;
        }

        public PsuedoKeyboardEntry second(final RedstoneLinkNetworkHandler.Frequency newFrequency) {
            this.second = newFrequency;
            return this;
        }

        public IntegratedLink finishModifications() {
            int slot1 = this.index * 2;
            int slot2 = this.index * 2 + 1;

            this.first(RedstoneLinkNetworkHandler.Frequency.of(ViewSeekerScreen.this.getMenu().ghostInventory.getStackInSlot(slot1)));
            this.second(RedstoneLinkNetworkHandler.Frequency.of(ViewSeekerScreen.this.getMenu().ghostInventory.getStackInSlot(slot2)));

            final IntegratedLink entry = new IntegratedLink(
                    this.first,
                    this.second,
                    this.linkID,
                    ViewSeekerScreen.this.menu.contentHolder.getBlockPos()
            );

            return  entry;
        }
    }
}
