package mod.ds928.viewcontrol.blocks.viewseeker;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class ViewSeekerRSLinkFreqSlot extends ValueBoxTransform.Dual {

    public ViewSeekerRSLinkFreqSlot(boolean first) {
        super(first);
    }

    Vec3 horizontal = VecHelper.voxelSpace(10f, 5.5f, 2.5f);
    Vec3 vertical = VecHelper.voxelSpace(10f, 2.5f, 5.5f);

    @Override
    public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
        Vec3 location = VecHelper.voxelSpace(8f, 3.01f, 5.5f);

        if (true) {
            location = VecHelper.voxelSpace(8f, 16.f, 0.f);
            if (isFirst())
                location = location.add(0, 0, 5 / 16f);
            return rotateHorizontally(state, location);
        }

        if (isFirst())
            location = location.add(0, 0, 5 / 16f);
        location = VecHelper.rotateCentered(location, 0, Direction.Axis.X);
        return location;
    }

    @Override
    public void rotate(LevelAccessor level, BlockPos pos, BlockState state, PoseStack ms) {
        /*
        float yRot = facing.getAxis()
                .isVertical() ? 0 : AngleHelper.horizontalAngle(facing) + 180;
        float xRot = facing == Direction.UP ? 90 : facing == Direction.DOWN ? 270 : 0;
        TransformStack.of(ms)
                .rotateYDegrees(yRot)
                .rotateXDegrees(xRot);

         */
    }

    @Override
    public float getScale() {
        return .4975f;
    }

}
