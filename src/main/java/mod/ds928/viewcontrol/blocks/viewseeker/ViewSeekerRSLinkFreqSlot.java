package mod.ds928.viewcontrol.blocks.viewseeker;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class ViewSeekerRSLinkFreqSlot<T> extends ValueBoxTransform.Dual {
    private Direction plane;
    T hardVal;
    protected ViewSeekerRSLinkFreqSlot(boolean first, Direction direction) {
        super(first);
        this.plane = direction;
    }


    public ViewSeekerRSLinkFreqSlot(boolean first) {
        this(first, Direction.UP);
    }

    public static java.util.function.Function<Boolean, ViewSeekerRSLinkFreqSlot> create(Direction direction) {
        return first -> new ViewSeekerRSLinkFreqSlot(first, direction);
    }
    @Override
    public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
        Vec3 location = null;

        switch(this.plane)
        {
            case UP:
            {
                location = VecHelper.voxelSpace(8f, 16.f, 4.f);
                break;
            }
            case DOWN:
            {
                location = VecHelper.voxelSpace(8f, 0.f, 4.f);
                break;
            }
        }

        if (isFirst())
        {
            switch(this.plane)
            {
                case DOWN:
                case UP:
                {
                    location = location.add(0, 0, 8 / 16f);
                    break;
                }
            }
        }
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
        //ms.mulPose((Axis.YP.rotationDegrees(90)));
        switch (this.plane)
        {
            case Direction.UP:
            {
                ms.mulPose((Axis.XP.rotationDegrees(90)));
                break;
            }
        }

    }

    @Override
    public float getScale() {
        return .4975f;
    }

}
