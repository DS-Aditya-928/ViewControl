package mod.ds928.viewcontrol.collections;

import com.mojang.blaze3d.systems.RenderSystem;
import mod.ds928.viewcontrol.ViewControl;
import net.createmod.catnip.gui.UIRenderHelper;
import net.createmod.catnip.gui.element.ScreenElement;
import net.createmod.catnip.theme.Color;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public enum SimGUITextures implements ScreenElement {

    VIEWSEEKER_GUI("view_seeker_gui", 0, 0, 238, 232);

    @NotNull
    public final ResourceLocation location;

    public final int width, height;
    public final int startX, startY;
    public final int texWidth, texHeight;

    SimGUITextures(final String location, final int width, final int height) {
        this(location, 0, 0, width, height);
    }

    SimGUITextures(final int startX, final int startY) {
        this("icons", startX * 16, startY * 16, 16, 16);
    }

    SimGUITextures(final String location, final int startX, final int startY, final int width, final int height) {
        this(ViewControl.MODID, location, startX, startY, width, height);
    }

    SimGUITextures(final String location, final int startX, final int startY, final int width, final int height, final int texWidth, final int texHeight) {
        this(ViewControl.MODID, location, startX, startY, width, height, texWidth, texHeight);
    }

    SimGUITextures(final String namespace, final String location, final int startX, final int startY, final int width, final int height) {
        this(namespace, location, startX, startY, width, height, 256, 256);
    }

    SimGUITextures(final ResourceLocation location, final int startX, final int startY, final int width, final int height, final int texWidth, final int texHeight) {
        this.location = location;
        this.width = width;
        this.height = height;
        this.startX = startX;
        this.startY = startY;
        this.texWidth = texWidth;
        this.texHeight = texHeight;
    }

    SimGUITextures(final String namespace, final String location, final int startX, final int startY, final int width, final int height, final int texWidth, final int texHeight) {
        final ResourceLocation loc = ResourceLocation.tryBuild(namespace, "textures/gui/" + location + ".png");
        ViewControl.LOGGER.info("ResourceLoc {}", loc.toString());
        assert loc != null; //location should never be null here, if it is, we messed up

        this.location = loc;
        this.width = width;
        this.height = height;
        this.startX = startX;
        this.startY = startY;
        this.texWidth = texWidth;
        this.texHeight = texHeight;
    }

    public void bind() {
        RenderSystem.setShaderTexture(0, this.location);
    }

    public void render(final GuiGraphics graphics, final int x, final int y) {
        graphics.blit(this.location, x, y, this.startX, this.startY, this.width, this.height, this.texWidth, this.texHeight);
    }

    public void render (final GuiGraphics graphics, final int x, final int y, final int width, final int height) {
        graphics.blit(this.location, x, y, this.startX, this.startY, width, height, this.texWidth, this.texHeight);
    }

    public void render(final GuiGraphics graphics, final int x, final int y, final Color c) {
        this.bind();
        UIRenderHelper.drawColoredTexture(graphics, c, x, y, 0, this.startX, this.startY, this.width, this.height, this.texWidth, this.texHeight);
    }
}
