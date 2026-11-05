package mod.ds928.viewcontrol.collections;

import com.tterrag.registrate.builders.MenuBuilder;
import com.tterrag.registrate.util.entry.MenuEntry;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import dev.architectury.registry.menu.MenuRegistry;
import mod.ds928.viewcontrol.ViewControl;
import mod.ds928.viewcontrol.blocks.viewseeker.screen.ViewSeekerMenuCommon;
import mod.ds928.viewcontrol.blocks.viewseeker.screen.ViewSeekerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;

public class SimMenuTypes {
    public static final MenuEntry<ViewSeekerMenuCommon> VIEW_SEEKER =
            SimMenuTypes.register(
                    "view_seeker",
                    ViewSeekerMenuCommon::new,
                    () -> ViewSeekerScreen::new
            );

    private static <C extends AbstractContainerMenu, S extends Screen & MenuAccess<C>> MenuEntry<C> register(
            final String name, final MenuBuilder.ForgeMenuFactory<C> factory, final NonNullSupplier<MenuBuilder.ScreenFactory<C, S>> screenFactory) {

        return ViewControl.REGISTRATE
                .menu(name, factory, screenFactory)
                .register();
    }

    public static void register() {}
}
