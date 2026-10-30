package mod.ds928.viewcontrol.blocks.viewseeker;

import com.google.common.collect.ImmutableList;
import com.simibubi.create.Create;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.content.redstone.link.RedstoneLinkFrequencySlot;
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
import dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.screen.LinkedTypewriterMenuCommon;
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
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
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

public class ViewSeekerBlockEntity extends SmartBlockEntity  {
    private static final Pose3dc IDENTITY_POSE = new Pose3d(new Vector3d(), new Quaterniond(), new Vector3d(), new Vector3d(1.0));
    private final EnumMap<Direction, Integer> redstoneMap;

    private float deadzoneDeg = 3.f;
    private LinkBehaviour link;

    private ViewSeekerScrollValueBehaviour axisBehaviour;

    //stored separately for goggle information and display sources
    private double ZAngle;
    private double XAngle;

    protected Player boundPlayer = null;

    public ViewSeekerBlockEntity(final BlockEntityType<?> type, final BlockPos pos, final BlockState state) {
        super(type, pos, state);
        
        this.redstoneMap = new EnumMap<>(Direction.class);
        for (final Direction dir : Iterate.directions) {
            this.redstoneMap.put(dir, 0);
        }
    }

    @Override
    public void addBehaviours(final List<BlockEntityBehaviour> behaviours) {
        (this.axisBehaviour = new ViewSeekerScrollValueBehaviour(this)).between(-90, 90);
        this.axisBehaviour.primaryValue = 45;
        this.axisBehaviour.secondaryValue = 45;

        createLink();
        behaviours.add(link);
    }

    protected void createLink() {
        ViewControl.LOGGER.info("Created link");
        Pair<ValueBoxTransform, ValueBoxTransform> slots =
                ValueBoxTransform.Dual.makeSlots(ViewSeekerRSLinkFreqSlot::new);
        link = LinkBehaviour.transmitter(this, slots, this::getSignal);

    }

    public int getSignal(){return 0;}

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
            Vector3d worldLookDir = getWorldLookDir();

            //MODIFY worldLookDir IF NEEDED
            Entity ridingEntity = boundPlayer.getVehicle();
            if(ridingEntity != null)
            {
                SubLevelAccess baseLevel = Sable.HELPER.getContaining(ridingEntity);
                if(baseLevel != null)
                {
                    Quaterniondc liveQ = baseLevel.logicalPose().orientation();;
                    Quaterniond Q = new Quaterniond(liveQ);
                    worldLookDir = worldLookDir.rotate(Q, new Vector3d());
                }
            }

            counter++;
            if(counter%20 == 0)
            {
                counter = 0;
                double worldYaw = Math.toDegrees(Math.atan2(-worldLookDir.x, worldLookDir.z));
                double worldPitch = Math.toDegrees(-Math.asin(Mth.clamp( worldLookDir.y, -1.0F, 1.0F)));

                worldYaw = Mth.wrapDegrees(worldYaw);
                worldPitch = Mth.clamp(worldPitch, -90.0F, 90.0F);

                ViewControl.LOGGER.info("{} {}", worldPitch, worldYaw);
                ViewControl.LOGGER.info("{} {} {}", link.isAlive(), link.getNetworkKey(), link.getLocation().getZ());
            }

            if (subLevel == null)
                return;


            Quaterniond trueOrientation = new Quaterniond(subLevel.logicalPose().orientation());
            Vector3d localLookDir = new Vector3d(worldLookDir)
                    .normalize()
                    .rotate(new Quaterniond(trueOrientation).invert());

            double deltaYaw = Math.toDegrees(Math.atan2(-localLookDir.x, localLookDir.z));
            double deltaPitch = Math.toDegrees(Math.asin(Mth.clamp(localLookDir.y, -1.0, 1.0)));

            if(abs(deltaYaw) <= deadzoneDeg)
                deltaYaw = 0;
            if(abs(deltaPitch) <= deadzoneDeg)
                deltaPitch = 0;

            this.ZAngle = Mth.clamp(deltaYaw/3, -14, 14);
            this.XAngle = Mth.clamp(deltaPitch/3, -14, 14);

            this.setPower((int) this.ZAngle, Direction.EAST);
            this.setPower((int) -this.ZAngle, Direction.WEST);
            this.setPower((int) this.XAngle, Direction.SOUTH);
            this.setPower((int) -this.XAngle, Direction.NORTH);
        }
    }

    private @NotNull Vector3d getWorldLookDir() {
        Vec2 viewAngle = new Vec2(this.boundPlayer.getXRot(), this.boundPlayer.getYRot());
        double localPitchRad = Math.toRadians(viewAngle.x);
        double localYawRad   = Math.toRadians(viewAngle.y);

        double f = Math.cos(-localYawRad - Math.PI);
        double f1 = Math.sin(-localYawRad - Math.PI);
        double f2 = -Math.cos(-localPitchRad);
        double f3 = Math.sin(-localPitchRad);

        //THIS IS OUR MATH BASIS
        return new Vector3d(f1 * f2, f3, f * f2);
    }

    private void setPower(final int newPower, final Direction dir) {

        if (this.redstoneMap.get(dir) != newPower) {
            this.redstoneMap.put(dir, newPower);
            this.level.updateNeighborsAt(this.worldPosition, this.getBlockState().getBlock());
            this.level.updateNeighborsAt(this.worldPosition.relative(dir), this.getBlockState().getBlock());
        }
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
            /*
            tag.putFloat("Angle1", (float) this.eulerAngles.x);
            tag.putFloat("Angle2", (float) this.eulerAngles.y);
            tag.putFloat("Angle3", (float) this.eulerAngles.z);
            tag.putFloat("Vel1", (float) this.angleVelocities.x);
            tag.putFloat("Vel2", (float) this.angleVelocities.y);
            tag.putFloat("Vel3", (float) this.angleVelocities.z);
             */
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
            /*
            float x = tag.getFloat("Angle1");
            float y = tag.getFloat("Angle2");
            float z = tag.getFloat("Angle3");
            this.eulerAngles = new Vector3d(x, y, z);
            x = tag.getFloat("Vel1");
            y = tag.getFloat("Vel2");
            z = tag.getFloat("Vel3");
            this.angleVelocities = new Vector3d(x, y, z);
             */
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

    /*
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
    */
}
