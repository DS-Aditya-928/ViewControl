package mod.ds928.viewcontrol.collections;

import com.tterrag.registrate.util.entry.BlockEntityEntry;
import mod.ds928.viewcontrol.ViewControl;
import mod.ds928.viewcontrol.blocks.viewseeker.ViewSeekerBlockEntity;
import mod.ds928.viewcontrol.blocks.viewseeker.ViewSeekerRenderer;

public class ViewControlBlockEntities {

    public static final BlockEntityEntry<ViewSeekerBlockEntity> VIEW_SEEKER = ViewControl.REGISTRATE
            .blockEntity("view_seeker", ViewSeekerBlockEntity::new)
            .validBlocks(ViewControlBlocks.VIEW_SEEKER)
            .renderer(() -> ViewSeekerRenderer::new)
            .register();

    public static void register(){}
}
