package mod.ds928.viewcontrol.collections;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllTags;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.foundation.data.BlockStateGen;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tterrag.registrate.util.entry.BlockEntry;
import dev.simulated_team.simulated.index.SimItems;
import mod.ds928.viewcontrol.ViewControl;
import mod.ds928.viewcontrol.blocks.viewseeker.ViewSeekerBlock;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import static com.simibubi.create.foundation.data.ModelGen.customItemModel;

public class ViewControlBlocks {
    public static final BlockEntry<ViewSeekerBlock> VIEW_SEEKER =
            ViewControl.REGISTRATE.block("view_seeker", ViewSeekerBlock::new)
                    //.addLayer(() -> RenderType::cutoutMipped)
                    .properties(BlockBehaviour.Properties::noOcclusion)
                    .initialProperties(SharedProperties::softMetal)
                    .properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW))
                    .tag(BlockTags.MINEABLE_WITH_PICKAXE)
                    .tag(BlockTags.MINEABLE_WITH_AXE)
                    .tag(AllTags.AllBlockTags.SAFE_NBT.tag)
                    //.transform(DisplaySource.displaySource(SimDisplaySources.GIMBAL_DISPLAY))
                    .recipe((c, p) -> ShapedRecipeBuilder.shaped(RecipeCategory.MISC, c.get(), 1)
                            .pattern("C")
                            .pattern("G")
                            .pattern("B")
                            .define('C', Items.ENDER_EYE)
                            .define('G', SimItems.GYRO_MECHANISM)
                            .define('B', AllBlocks.BRASS_CASING)
                            //.unlockedBy("has_ingredient", RegistrateRecipeProvider.has(SimItems.GYRO_MECHANISM))
                            .save(p)
                    )
                    .blockstate(BlockStateGen.horizontalAxisBlockProvider(true))
                    .item()
                    .transform(customItemModel())
                    .register();

    public static void register() {};
}
