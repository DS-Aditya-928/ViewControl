package mod.ds928.viewcontrol.blocks.viewseeker;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import mod.ds928.viewcontrol.collections.ViewControlBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.jetbrains.annotations.NotNull;

public class ViewSeekerBlock extends HorizontalDirectionalBlock implements IBE<ViewSeekerBlockEntity>, IWrenchable {
    public ViewSeekerBlock(final Properties pProperties) {
        super(pProperties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return null;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
        super.createBlockStateDefinition(builder);
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }


    @Override
    public boolean isSignalSource(final BlockState state) {
        return false;
    }

    @Override
    public Class<ViewSeekerBlockEntity> getBlockEntityClass() {
        return ViewSeekerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ViewSeekerBlockEntity> getBlockEntityType() {
        return ViewControlBlockEntities.VIEW_SEEKER.get();
    }

    @Override
    public @NotNull VoxelShape getShape(final @NotNull BlockState pState, final @NotNull BlockGetter pLevel, final @NotNull BlockPos pPos, final @NotNull CollisionContext ctx) {
        return Shapes.block();
    }

    @Override
    public InteractionResult onWrenched(final BlockState state, final UseOnContext context) {

        final InteractionResult result = IWrenchable.super.onWrenched(state, context);

        if(result == InteractionResult.SUCCESS)
        {
            if(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof final ViewSeekerBlockEntity be)
            {

            }
        }
        return result;
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(final ItemStack itemStack, final BlockState blockState, final Level level, final BlockPos blockPos, final Player player, final InteractionHand interactionHand, final BlockHitResult blockHitResult) {
        final ItemStack heldItem = player.getItemInHand(interactionHand);

        if (heldItem.isEmpty() && interactionHand == InteractionHand.MAIN_HAND) {
            final MutableBoolean success = new MutableBoolean(false);

            this.withBlockEntityDo(level, blockPos, (be) -> {
                if (player.isShiftKeyDown()) {
                    if (!level.isClientSide) {
                        this.displayScreen(be, player);
                    } else {

                    }

                    success.setTrue();
                    return;
                }
            });
        }
        return super.useItemOn(itemStack, blockState, level, blockPos, player, interactionHand, blockHitResult);
    }

    protected void displayScreen(final ViewSeekerBlockEntity be, final Player player) {
        player.openMenu(be, be::sendToMenu);
    }
}
