package mod.ds928.viewcontrol.blocks.viewseeker;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import mod.ds928.viewcontrol.collections.ViewControlBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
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
    public static final Property<Direction.Axis> HORIZONTAL_AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public ViewSeekerBlock(final Properties pProperties) {
        super(pProperties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return null;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_AXIS);
        super.createBlockStateDefinition(builder);
    }
    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext context) {
        return this.defaultBlockState().setValue(HORIZONTAL_AXIS, context.getHorizontalDirection().getClockWise().getAxis());
    }


    @Override
    public boolean isSignalSource(final BlockState state) {
        return true;
    }

    public int getSignal(final BlockState pState, final BlockGetter pLevel, final BlockPos pPos, final Direction side) {
        final ViewSeekerBlockEntity be = this.getBlockEntity(pLevel, pPos);
        if (be == null)
            return 0;

        return be.getPower(side.getOpposite());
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
    public BlockState rotate(final BlockState state, final Rotation rot) {
        final Direction.Axis axis = state.getValue(HORIZONTAL_AXIS);
        return state.setValue(HORIZONTAL_AXIS,
                rot.rotate(Direction.get(Direction.AxisDirection.POSITIVE, axis)).getAxis());
    }

    @Override
    public VoxelShape getShape(final BlockState pState, final BlockGetter pLevel, final BlockPos pPos, final CollisionContext ctx) {
        return Shapes.block();
    }

    @Override
    public BlockState mirror(final BlockState state, final Mirror mirrorIn) {
        return state;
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
