package mod.ds928.viewcontrol.blocks.viewseeker;

import com.google.common.collect.ImmutableList;
import com.simibubi.create.Create;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBoard;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsFormatter;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.content.blocks.gimbal_sensor.GimbalSensorBlock;
import dev.simulated_team.simulated.data.SimLang;
import mod.ds928.viewcontrol.ViewControl;
import mod.ds928.viewcontrol.blocks.viewseeker.screen.ViewSeekerMenuCommon;
import mod.ds928.viewcontrol.collections.SimMenuTypes;
import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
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
import org.joml.Vector3d;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static java.lang.Math.*;

public class ViewSeekerBlockEntity extends SmartBlockEntity implements MenuProvider {
    private static final Pose3dc IDENTITY_POSE = new Pose3d(new Vector3d(), new Quaterniond(), new Vector3d(), new Vector3d(1.0));
    private final EnumMap<Direction, Integer> redstoneMap;

    protected int deadzoneDeciDeg = 0;
    private double deltaYaw;
    private double deltaPitch;

    private EnumMap<Direction, LinkBehaviour> links;

    private ViewSeekerScrollValueBehaviour scrollValueBehaviour;
    private DeadzoneScrollValueBehaviour dzScrollValueBehaviour;

    //stored separately for goggle information and display sources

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
        behaviours.add((this.dzScrollValueBehaviour = new DeadzoneScrollValueBehaviour(this)));

        this.links = new EnumMap<>(Direction.class);

        Pair<ValueBoxTransform, ValueBoxTransform> upSlots =
                ValueBoxTransform.Dual.makeSlots(ViewSeekerRSLinkFreqSlot.create(Direction.UP));
        links.put(Direction.UP, LinkBehaviour.transmitter(this, upSlots, this::getSignal));
        behaviours.add(links.get(Direction.UP));

        Pair<ValueBoxTransform, ValueBoxTransform> downSlots =
                ValueBoxTransform.Dual.makeSlots(ViewSeekerRSLinkFreqSlot.create(Direction.DOWN));
        links.put(Direction.DOWN, LinkBehaviour.transmitter(this, downSlots, this::getSignal));
        //behaviours.add(links.get(Direction.DOWN));

        ViewControl.LOGGER.info("Created link");
    }

    public int getSignal(){return 0;}
    public int getSignal2(){return 2;}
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
            }

            if (subLevel == null)
                return;


            Quaterniond trueOrientation = new Quaterniond(subLevel.logicalPose().orientation());
            Vector3d localLookDir = new Vector3d(worldLookDir)
                    .normalize()
                    .rotate(new Quaterniond(trueOrientation).invert());

            double deltaYaw = Math.toDegrees(Math.atan2(-localLookDir.x, localLookDir.z));
            double deltaPitch = Math.toDegrees(Math.asin(Mth.clamp(localLookDir.y, -1.0, 1.0)));

            if(abs(deltaYaw) <= (this.deadzoneDeciDeg/10.f))
                deltaYaw = 0;
            if(abs(deltaPitch) <= (this.deadzoneDeciDeg/10.f))
                deltaPitch = 0;

            this.deltaYaw = Mth.clamp(deltaYaw/3, -14, 14);
            this.deltaPitch = Mth.clamp(deltaPitch/3, -14, 14);

            this.setPower((int) this.deltaYaw, Direction.EAST);
            this.setPower((int) -this.deltaYaw, Direction.WEST);
            this.setPower((int) this.deltaPitch, Direction.SOUTH);
            this.setPower((int) -this.deltaPitch, Direction.NORTH);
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

    @Override
    protected void write(final CompoundTag tag, final HolderLookup.Provider registries, final boolean clientPacket) {
        super.write(tag, registries, clientPacket);

        final CompoundTag powers = new CompoundTag();
        for (final Map.Entry<Direction, Integer> entry : this.redstoneMap.entrySet()) {
            powers.putInt(entry.getKey().getName(), entry.getValue());
        }

        tag.putDouble("x_angle", this.deltaPitch);
        tag.putDouble("z_angle", this.deltaYaw);
        tag.putInt("dz_angle", this.deadzoneDeciDeg);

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

        this.deltaPitch = tag.getDouble("x_angle");
        this.deltaYaw = tag.getDouble("z_angle");
        this.deadzoneDeciDeg = tag.getInt("dz_angle");
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.literal("View Seeker");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {
        return new ViewSeekerMenuCommon(SimMenuTypes.VIEW_SEEKER.get(), i, inventory, this);
    }

    //this is to control the values displayed on the boxes on the side.
    public class ViewSeekerScrollValueBehaviour extends ScrollValueBehaviour {
        protected Direction lastSide = Direction.UP;
        protected int primaryValue;
        protected int secondaryValue;
        protected Function<Integer, String> formatter;
        protected int min;
        protected int max;
        private ViewSeekerBlockEntity holdingBlock;

        public ViewSeekerScrollValueBehaviour(final ViewSeekerBlockEntity be) {
            super(Component.translatable("create.kinetics.valve_handle.rotated_angle"), be, new ViewSeekerValueBox(2));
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

    public class DeadzoneScrollValueBehaviour extends ScrollValueBehaviour {
        protected Function<Integer, String> formatter;
        protected int min = 0;
        protected int max = 100;
        private ViewSeekerBlockEntity holdingBlock;

        public DeadzoneScrollValueBehaviour(final ViewSeekerBlockEntity be) {
            super(Component.translatable("viewcontrol.value.deadzone"), be, new ViewSeekerValueBox(0));
            this.withFormatter(this.formatter = v -> (float)v/10.f + Component.translatable("create.generic.unit.degrees")
                    .getString());
            holdingBlock = be;
            holdingBlock.deadzoneDeciDeg = 0;
        }

        @Override
        public ValueSettingsBoard createBoard(final Player player, final BlockHitResult hitResult) {
            final ImmutableList<Component> rows = ImmutableList.of(Component.translatable("viewcontrol.value.deadzone"));
            return new ValueSettingsBoard(this.label, this.max, 10, rows, new ValueSettingsFormatter(this::formatValue));
        }

        @Override
        public void setValueSettings(final Player player, final ValueSettings valueSetting, final boolean ctrlHeld) {
            final int value = max(0, valueSetting.value());
            if (!valueSetting.equals(this.getValueSettings()))
                this.playFeedbackSound(this);
            this.setValue(value);
            ViewControl.LOGGER.info("Deadzone set (DECIDEGREES) {}", holdingBlock.deadzoneDeciDeg);
        }

        @Override
        public ValueSettings getValueSettings() {
            return new ValueSettings(0, this.getValue());
        }

        public MutableComponent formatValue(final ValueSettings settings) {
            return SimLang.number(max(0, settings.value()/10.f))
                    .add(Component.translatable(Create.ID + "." + "generic.unit.degrees"))
                    .component();
        }

        @Override
        public void write(final CompoundTag nbt, final HolderLookup.Provider registries, final boolean clientPacket) {
            nbt.putInt("ScrollValue1", holdingBlock.deadzoneDeciDeg);
            super.write(nbt, registries, clientPacket);
        }

        @Override
        public void read(final CompoundTag nbt, final HolderLookup.Provider registries, final boolean clientPacket) {
            holdingBlock.deadzoneDeciDeg = nbt.getInt("ScrollValue1");
            super.read(nbt, registries, clientPacket);
        }

        @Override
        public boolean writeToClipboard(HolderLookup.@NotNull Provider registries, CompoundTag tag, Direction side) {
            if(!acceptsValueSettings())
                return false;
            tag.putInt("ScrollValue1", holdingBlock.deadzoneDeciDeg);
            return true;
        }

        @Override
        public boolean readFromClipboard(HolderLookup.@NotNull Provider registries, CompoundTag tag, Player player, Direction side, boolean simulate) {
            if(!acceptsValueSettings()) return false;
            if(!tag.contains("ScrollValue1")) return true;
            if(simulate) return true;
            holdingBlock.deadzoneDeciDeg = tag.getInt("ScrollValue1");
            blockEntity.setChanged();
            blockEntity.sendData();
            return true;
        }

        @Override
        public int getValue() {
            return holdingBlock.deadzoneDeciDeg;
        }

        public void setValue(int value) {
            value = Mth.clamp(value, this.min, this.max);
            if (value == this.getValue())
                return;
            holdingBlock.deadzoneDeciDeg = value;
            this.blockEntity.setChanged();
            this.blockEntity.sendData();
        }

        @Override
        public String formatValue() {
            return this.formatter.apply(this.getValue());
        }
    }

    class ViewSeekerValueBox extends ValueBoxTransform.Sided {
        private int yIndex = 0;

        public ViewSeekerValueBox(int yIndex) {
            this.yIndex = yIndex;
        }

        @Override
        protected boolean isSideActive(final BlockState state, final Direction direction) {
            return direction == Direction.SOUTH;
        }

        @Override
        protected Vec3 getSouthLocation() {
            return VecHelper.voxelSpace(8, 4 + (yIndex * 4), 16 + yIndex);
        }

        @Override
        public boolean testHit(final LevelAccessor level, final BlockPos pos, final BlockState state, final Vec3 localHit) {
            final Vec3 offset = this.getLocalOffset(level, pos, state);

            if (offset == null)
                return false;

            return localHit.distanceTo(offset) < this.scale / 3.f;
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
