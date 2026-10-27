package mod.ds928.viewcontrol.blocks.viewseeker;

import com.google.common.collect.ImmutableList;
import com.simibubi.create.Create;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBoard;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsFormatter;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.content.blocks.gimbal_sensor.GimbalSensorBlock;
import dev.simulated_team.simulated.data.SimLang;
import mod.ds928.viewcontrol.ViewControl;
import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Rotations;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Quaternionf;
import org.joml.Vector3d;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.logging.Logger;

import static java.lang.Math.*;

public class ViewSeekerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    private static final Pose3dc IDENTITY_POSE = new Pose3d(new Vector3d(), new Quaterniond(), new Vector3d(), new Vector3d(1.0));
    private static final double MAX_ANGLE_X = Math.toRadians(90);
    private static final double MAX_ANGLE_Z = Math.toRadians(90);
    private final EnumMap<Direction, Integer> redstoneMap;

    // Client Animations
    private final Vector3d previousAngles = new Vector3d(0, 0, 0);
    private final Vector3d angleInertia = new Vector3d(110, 110, 34);
    private final Vector3d angleDamping = new Vector3d(0.2, 0.2, 0.2);


    private ViewSeekerScrollValueBehaviour axisBehaviour;
    private Vector3d eulerAngles = new Vector3d(0, 0, 0);
    private Vector3d angleVelocities = new Vector3d(0, 0, 0);
    private Quaterniond lastShellOrientation = null;

    //stored separately for goggle information and display sources
    private double ZAngle;
    private double XAngle;

    protected Player boundPlayer = null;

    public ViewSeekerBlockEntity(final BlockEntityType<?> type, final BlockPos pos, final BlockState state) {
        super(type, pos, state);

        //Unknown if this is needed, but better to be safe than sorry - cyvack
        this.redstoneMap = new EnumMap<>(Direction.class);
        for (final Direction dir : Iterate.directions) {
            this.redstoneMap.put(dir, 0);
        }
    }

    @Override
    public void addBehaviours(final List<BlockEntityBehaviour> behaviours) {
        behaviours.add((this.axisBehaviour = new ViewSeekerScrollValueBehaviour(this)).between(-90, 90));
        this.axisBehaviour.primaryValue = 45;
        this.axisBehaviour.secondaryValue = 45;
    }

    @Override
    public void initialize() {
        super.initialize();
    }
    int counter = 0;
    @Override
    public void tick() {
        super.tick();
        final SubLevel subLevel = Sable.HELPER.getContaining(this);
        final Pose3dc pose = subLevel != null ? subLevel.logicalPose() : IDENTITY_POSE;

        if(boundPlayer != null)
        {
            Vec2 viewAngle = new Vec2(this.boundPlayer.getXRot(), this.boundPlayer.getYRot());

            Entity ridingEntity = boundPlayer.getVehicle();

            if(ridingEntity != null)
            {
                SubLevelAccess baseLevel = Sable.HELPER.getContaining(ridingEntity);
                if(baseLevel != null)
                {
                    Quaterniondc liveQ = baseLevel.logicalPose().orientation();;

                    Quaterniond Q = new Quaterniond(liveQ);
                    double localPitchRad = Math.toRadians(viewAngle.x);
                    double localYawRad   = Math.toRadians(viewAngle.y);

                    double f = Math.cos(-localYawRad - Math.PI);
                    double f1 = Math.sin(-localYawRad - Math.PI);
                    double f2 = -Math.cos(-localPitchRad);
                    double f3 = Math.sin(-localPitchRad);

                    Vector3d localLookDir = new Vector3d(f1 * f2, f3, f * f2);
                    Vector3d worldLookDir = localLookDir.rotate(Q, new Vector3d());

                    double worldYaw = Math.toDegrees(Math.atan2(-worldLookDir.x, worldLookDir.z));
                    double worldPitch = Math.toDegrees(-Math.asin(Mth.clamp( worldLookDir.y, -1.0F, 1.0F)));

                    worldYaw = Mth.wrapDegrees(worldYaw);
                    worldPitch = Mth.clamp(worldPitch, -90.0F, 90.0F);

                    viewAngle = new Vec2((float) worldPitch, (float) worldYaw);
                }
            }

            counter++;
            if(counter%20 == 0)
            {
                counter = 0;


                ViewControl.LOGGER.info("{} {}", viewAngle.x, viewAngle.y);
            }
        }

        if (subLevel == null)
            return;

        final Vector3d ld = JOMLConversion.toJOML(Vec3.atLowerCornerOf(Direction.DOWN.getNormal()));
        subLevel.logicalPose().orientation().transformInverse(ld);

        this.XAngle = ld.y() < 0 || ld.z() * ld.z() > 0.001 ? atan2(ld.z(), -ld.y()) : 0;
        this.ZAngle = ld.y() < 0 || ld.x() * ld.x() > 0.001 ? atan2(ld.x(), -ld.y()) : 0;

        this.setPower(this.ZAngle, Direction.EAST);
        this.setPower(-this.ZAngle, Direction.WEST);

        this.setPower(this.XAngle, Direction.SOUTH);
        this.setPower(-this.XAngle, Direction.NORTH);
    }

    private void setPower(final double angle, final Direction dir) {
        final boolean alongPrimary = (dir.getAxis() == this.getBlockState().getValue(GimbalSensorBlock.HORIZONTAL_AXIS));
        final float angleLimit = alongPrimary ? this.axisBehaviour.primaryValue : this.axisBehaviour.secondaryValue;

        final int newPower = angleLimit == 0 ? 0 : Math.clamp((int) (14.5 * angle / Math.toRadians(angleLimit) + 0.5), 0, 15);
        if (this.redstoneMap.get(dir) != newPower) {
            this.redstoneMap.put(dir, newPower);
            this.level.updateNeighborsAt(this.worldPosition, this.getBlockState().getBlock());
            this.level.updateNeighborsAt(this.worldPosition.relative(dir), this.getBlockState().getBlock());
        }
    }

    public Quaternionf getBaseQuaternion() {
        final Quaternionf Q = new Quaternionf();
        final float angle = Direction.fromAxisAndDirection(this.getBlockState().getValue(GimbalSensorBlock.HORIZONTAL_AXIS), Direction.AxisDirection.POSITIVE).toYRot();
        Q.rotateY((float) Math.toRadians(angle));
        return Q;
    }

    public Quaternionf applyPrimaryQuaternion(final Quaternionf Q, final float partialTick) {
        Q.rotateZ(this.lerp((float) this.previousAngles.x, (float) this.eulerAngles.x, partialTick));
        return Q;
    }

    public Quaternionf applySecondaryQuaternion(final Quaternionf Q, final float partialTick) {
        Q.rotateX(this.lerp((float) this.previousAngles.y, (float) this.eulerAngles.y, partialTick));
        return Q;
    }

    public Quaternionf applyCompassQuaternion(final Quaternionf Q, final float partialTick) {
        Q.rotateY(this.lerp((float) this.previousAngles.z, (float) this.eulerAngles.z, partialTick));
        return Q;
    }

    private Vector3d transformBaseInverse(final Vector3d v, final Pose3dc ctx) {
        final float angle = Direction.fromAxisAndDirection(this.getBlockState().getValue(GimbalSensorBlock.HORIZONTAL_AXIS), Direction.AxisDirection.POSITIVE).toYRot();
        ctx.orientation().transformInverse(v);
        v.rotateY(-Math.toRadians(angle));
        return v;
    }

    private Vector3d transformPrimaryInverse(final Vector3d v) {
        v.rotateZ(-this.eulerAngles.x);
        return v;
    }

    private Vector3d transformSecondaryInverse(final Vector3d v) {
        v.rotateX(-this.eulerAngles.y);
        return v;
    }

    private Vector3d transformCompassInverse(final Vector3d v) {
        v.rotateY(-this.eulerAngles.z);
        return v;
    }

    float lerp(final float a, final float b, final float t) {
        return a * (1 - t) + b * t;
    }

    public int getPower(final Direction dir) {
        return this.redstoneMap.get(dir);
    }

    public double getZAngle() {
        return this.ZAngle;
    }

    public double getXAngle() {
        return this.XAngle;
    }

    @Override
    protected void write(final CompoundTag tag, final HolderLookup.Provider registries, final boolean clientPacket) {
        super.write(tag, registries, clientPacket);

        final CompoundTag powers = new CompoundTag();
        for (final Map.Entry<Direction, Integer> entry : this.redstoneMap.entrySet()) {
            powers.putInt(entry.getKey().getName(), entry.getValue());
        }
        if (!clientPacket) {
            tag.putFloat("Angle1", (float) this.eulerAngles.x);
            tag.putFloat("Angle2", (float) this.eulerAngles.y);
            tag.putFloat("Angle3", (float) this.eulerAngles.z);
            tag.putFloat("Vel1", (float) this.angleVelocities.x);
            tag.putFloat("Vel2", (float) this.angleVelocities.y);
            tag.putFloat("Vel3", (float) this.angleVelocities.z);
        }

        tag.putDouble("x_angle", this.XAngle);
        tag.putDouble("zz_angle", this.ZAngle);

        tag.put("Powers", powers);
    }

    @Override
    protected void read(final CompoundTag tag, final HolderLookup.Provider registries, final boolean clientPacket) {
        super.read(tag, registries, clientPacket);

        if (tag.contains("Powers")) {
            final CompoundTag powers = (CompoundTag) tag.get("Powers");
            for (final Map.Entry<Direction, Integer> entry : this.redstoneMap.entrySet()) {
                entry.setValue(powers.getInt(entry.getKey().getName()));
            }
        }
        if (!clientPacket) {
            float x = tag.getFloat("Angle1");
            float y = tag.getFloat("Angle2");
            float z = tag.getFloat("Angle3");
            this.eulerAngles = new Vector3d(x, y, z);
            x = tag.getFloat("Vel1");
            y = tag.getFloat("Vel2");
            z = tag.getFloat("Vel3");
            this.angleVelocities = new Vector3d(x, y, z);
        }

        this.XAngle = tag.getDouble("x_angle");
        this.ZAngle = tag.getDouble("z_angle");
    }

    //this is to control the values displayed on the boxes on the side.
    public static class ViewSeekerScrollValueBehaviour extends ScrollValueBehaviour {
        protected Direction lastSide = Direction.NORTH;
        protected int primaryValue;
        protected int secondaryValue;
        protected Function<Integer, String> formatter;
        protected int min;
        protected int max;
        private ViewSeekerBlockEntity holdingBlock;

        public ViewSeekerScrollValueBehaviour(final ViewSeekerBlockEntity be) {
            super(Component.translatable("create.kinetics.valve_handle.rotated_angle"), be, new GimbalSensorValueBox(be));
            this.withFormatter(this.formatter = v -> Math.abs(v) + Component.translatable("create.generic.unit.degrees")
                    .getString());
            holdingBlock = be;
            this.primaryValue = 0;
            this.secondaryValue = 0;
        }

        public ScrollValueBehaviour between(final int min, final int max) {
            this.min = min;
            this.max = max;
            return super.between(min, max);
        }

        public boolean isPrimaryAxis() {
            final Direction.Axis blockAxis = this.blockEntity.getBlockState().getValue(GimbalSensorBlock.HORIZONTAL_AXIS);
            return this.lastSide.getAxis().isHorizontal() && this.lastSide.getAxis() != blockAxis;
        }

        @Override
        public ValueSettingsBoard createBoard(final Player player, final BlockHitResult hitResult) {
            final ImmutableList<Component> rows = ImmutableList.of(Component.literal("\u27f3") // ⟳
                            .withStyle(ChatFormatting.BOLD),
                    Component.literal("\u27f2") // ⟲
                            .withStyle(ChatFormatting.BOLD));
            return new ValueSettingsBoard(this.label, 90, 15, rows, new ValueSettingsFormatter(this::formatValue));
        }

        @Override
        public void setValueSettings(final Player player, final ValueSettings valueSetting, final boolean ctrlHeld) {
            final int value = max(0, valueSetting.value());
            if (!valueSetting.equals(this.getValueSettings()))
                this.playFeedbackSound(this);
            this.setValue(valueSetting.row() == 0 ? -value : value);
            holdingBlock.boundPlayer = player;
            ViewControl.LOGGER.info("Player bound! {}", holdingBlock.boundPlayer.getName());
        }

        @Override
        public ValueSettings getValueSettings() {
            return new ValueSettings(this.getValue() < 0 ? 0 : 1, Math.abs(this.getValue()));
        }

        public MutableComponent formatValue(final ValueSettings settings) {
            return SimLang.number(max(0, Math.abs(settings.value())))
                    .add(Component.translatable(Create.ID + "." + "generic.unit.degrees"))
                    .component();
        }

        @Override
        public void write(final CompoundTag nbt, final HolderLookup.Provider registries, final boolean clientPacket) {
            nbt.putInt("ScrollValue1", this.primaryValue);
            nbt.putInt("ScrollValue2", this.secondaryValue);
            super.write(nbt, registries, clientPacket);
        }

        @Override
        public void read(final CompoundTag nbt, final HolderLookup.Provider registries, final boolean clientPacket) {
            this.primaryValue = nbt.getInt("ScrollValue1");
            this.secondaryValue = nbt.getInt("ScrollValue2");
            super.read(nbt, registries, clientPacket);
        }

        @Override
        public boolean writeToClipboard(HolderLookup.@NotNull Provider registries, CompoundTag tag, Direction side) {
            if(!acceptsValueSettings())
                return false;
            tag.putInt("ScrollValue1", this.primaryValue);
            tag.putInt("ScrollValue2", this.secondaryValue);
            return true;
        }

        @Override
        public boolean readFromClipboard(HolderLookup.@NotNull Provider registries, CompoundTag tag, Player player, Direction side, boolean simulate) {
            if(!acceptsValueSettings()) return false;
            if(!tag.contains("ScrollValue1") || !tag.contains("ScrollValue2")) return true;
            if(simulate) return true;
            this.primaryValue = tag.getInt("ScrollValue1");
            this.secondaryValue = tag.getInt("ScrollValue2");
            blockEntity.setChanged();
            blockEntity.sendData();
            return true;
        }

        @Override
        public int getValue() {
            return this.isPrimaryAxis() ? this.primaryValue : this.secondaryValue;
        }

        public void setValue(int value) {
            value = Mth.clamp(value, this.min, this.max);
            if (value == this.getValue())
                return;
            if (this.isPrimaryAxis())
                this.primaryValue = value;
            else
                this.secondaryValue = value;
            //callback.accept(value);
            this.blockEntity.setChanged();
            this.blockEntity.sendData();
        }

        @Override
        public String formatValue() {
            return this.formatter.apply(this.getValue());
        }
    }

    public static class GimbalSensorValueBox extends ValueBoxTransform.Sided {
        ViewSeekerBlockEntity be;

        public GimbalSensorValueBox(final ViewSeekerBlockEntity be) {
            this.be = be;
        }

        public Sided fromSide(final Direction direction) {
            this.direction = direction;
            this.be.axisBehaviour.lastSide = direction;
            return this;
        }

        @Override
        protected boolean isSideActive(final BlockState state, final Direction direction) {
            final boolean a = (direction.getAxis() == state.getValue(GimbalSensorBlock.HORIZONTAL_AXIS));
            return direction.getAxis().isHorizontal();// && (a == primaryAxis);
        }

        @Override
        protected Vec3 getSouthLocation() {
            return VecHelper.voxelSpace(8, 8, 16);
        }

        @Override
        public boolean testHit(final LevelAccessor level, final BlockPos pos, final BlockState state, final Vec3 localHit) {
            final Vec3 offset = this.getLocalOffset(level, pos, state);

            if (offset == null)
                return false;

            return localHit.distanceTo(offset) < this.scale / 1.5f;
        }

    }


    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
//        tooltip.add(Component.literal("hello"));
        Component x = SimLang.text("%.2f".formatted(Math.toDegrees(this.getXAngle())))
                .style(ChatFormatting.RED)
                .component();
        Component z = SimLang.text("%.2f".formatted(Math.toDegrees(this.getZAngle())))
                .style(ChatFormatting.BLUE)
                .component();

        SimLang.blockName(getBlockState())
                .forGoggles(tooltip, 1);
        SimLang.translate("gimbal_sensor.x_angle", x)
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip, 2);
        SimLang.translate("gimbal_sensor.z_angle", z)
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip, 2);


        return true;
    }
}
