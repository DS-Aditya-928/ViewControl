package mod.ds928.viewcontrol.blocks.viewseeker;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.simibubi.create.Create;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler;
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
import dev.simulated_team.simulated.data.SimLang;
import mod.ds928.viewcontrol.ViewControl;
import mod.ds928.viewcontrol.blocks.viewseeker.screen.ViewSeekerMenuCommon;
import mod.ds928.viewcontrol.collections.SimMenuTypes;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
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


    protected int deadzoneDeciDeg = 25;
    private double deltaYaw;
    private double deltaPitch;

    public enum LinkSlot {
        P_DELTAYAW, N_DELTAYAW, P_DELTAPITCH, N_DELTAPITCH
    }

    private final EnumMap<LinkSlot, IntegratedLink> redstoneLinks = new EnumMap<>(LinkSlot.class);
    private EnumMap<LinkSlot, IntegratedLink> newRedstoneLinks;

    protected Player boundPlayer = null;

    public ViewSeekerBlockEntity(final BlockEntityType<?> type, final BlockPos pos, final BlockState state) {
        super(type, pos, state);

        redstoneLinks.put(LinkSlot.P_DELTAYAW,
                new IntegratedLink(RedstoneLinkNetworkHandler.Frequency.EMPTY, RedstoneLinkNetworkHandler.Frequency.EMPTY, "Δ Yaw+", pos));
        redstoneLinks.put(LinkSlot.N_DELTAYAW,
                new IntegratedLink(RedstoneLinkNetworkHandler.Frequency.EMPTY, RedstoneLinkNetworkHandler.Frequency.EMPTY, "Δ Yaw-", pos));
        redstoneLinks.put(LinkSlot.P_DELTAPITCH,
                new IntegratedLink(RedstoneLinkNetworkHandler.Frequency.EMPTY, RedstoneLinkNetworkHandler.Frequency.EMPTY, "Δ Pitch+", pos));
        redstoneLinks.put(LinkSlot.N_DELTAPITCH,
                new IntegratedLink(RedstoneLinkNetworkHandler.Frequency.EMPTY, RedstoneLinkNetworkHandler.Frequency.EMPTY, "Δ Pitch-", pos));
    }

    @Override
    public void addBehaviours(final List<BlockEntityBehaviour> behaviours) {

        behaviours.add(new DeadzoneScrollValueBehaviour(this));

        ViewControl.LOGGER.info("Created link");
    }

    @Override
    public void initialize() {
        super.initialize();
    }
    int counter = 0;
    @Override
    public void tick() {
        super.tick();

        if(newRedstoneLinks != null)
        {
            for (ViewSeekerBlockEntity.LinkSlot slot : ViewSeekerBlockEntity.LinkSlot.values()) {
                Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level, redstoneLinks.get(slot));
            }

            redstoneLinks.putAll(newRedstoneLinks);
            newRedstoneLinks = null;

            for (ViewSeekerBlockEntity.LinkSlot slot : ViewSeekerBlockEntity.LinkSlot.values()) {
                Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level, redstoneLinks.get(slot));
            }
        }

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
                    Quaterniondc liveQ = baseLevel.logicalPose().orientation();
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

                ViewControl.LOGGER.info("{} {} {}", worldPitch, worldYaw, deadzoneDeciDeg);
            }

            if (subLevel == null)
                return;


            Quaterniond trueOrientation = new Quaterniond(subLevel.logicalPose().orientation());
            Vector3d localLookDir = new Vector3d(worldLookDir)
                    .normalize()
                    .rotate(new Quaterniond(trueOrientation).invert());

            final float facingYaw = getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot();
            deltaYaw = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-localLookDir.x, localLookDir.z)) - facingYaw);
            deltaPitch = Math.toDegrees(Math.asin(Mth.clamp(localLookDir.y, -1.0, 1.0)));
            ViewControl.LOGGER.info("{}, {}", deltaYaw, deltaPitch);

            if(abs(deltaYaw) <= (deadzoneDeciDeg/10.f))
                deltaYaw = 0;
            if(abs(deltaPitch) <= (deadzoneDeciDeg/10.f))
                deltaPitch = 0;

            deltaYaw = Mth.clamp(deltaYaw/3, -14, 14);
            deltaPitch = Mth.clamp(deltaPitch/3, -14, 14);

            deltaYaw = (deltaYaw < 0)?Mth.floor(deltaYaw):Mth.ceil(deltaYaw);
            deltaPitch = (deltaPitch < 0)?Mth.floor(deltaPitch):Mth.ceil(deltaPitch);

            redstoneLinks.get(LinkSlot.P_DELTAPITCH).updateStrength(level, (int) deltaPitch);
            redstoneLinks.get(LinkSlot.N_DELTAPITCH).updateStrength(level, (int) -deltaPitch);
            redstoneLinks.get(LinkSlot.P_DELTAYAW).updateStrength(level, (int) deltaYaw);
            redstoneLinks.get(LinkSlot.N_DELTAYAW).updateStrength(level, (int) -deltaYaw);
        }
    }

    @Override
    public void invalidate() {
        for (ViewSeekerBlockEntity.LinkSlot slot : ViewSeekerBlockEntity.LinkSlot.values()) {
            redstoneLinks.get(slot).updateStrength(level, 0);
            Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level, redstoneLinks.get(slot));
        }

        super.invalidate();
    }

    private @NotNull Vector3d getWorldLookDir() {
        Vec2 viewAngle = new Vec2(boundPlayer.getXRot(), boundPlayer.getYRot());
        double localPitchRad = Math.toRadians(viewAngle.x);
        double localYawRad   = Math.toRadians(viewAngle.y);

        double f = Math.cos(-localYawRad - Math.PI);
        double f1 = Math.sin(-localYawRad - Math.PI);
        double f2 = -Math.cos(-localPitchRad);
        double f3 = Math.sin(-localPitchRad);

        //THIS IS OUR MATH BASIS
        return new Vector3d(f1 * f2, f3, f * f2);
    }

    @Override
    protected void write(final CompoundTag tag, final HolderLookup.Provider registries, final boolean clientPacket) {
        super.write(tag, registries, clientPacket);

        tag.putDouble("x_angle", deltaPitch);
        tag.putDouble("z_angle", deltaYaw);
        tag.putInt("dz_angle", deadzoneDeciDeg);

        ListTag linksTag = new ListTag();
        for (Map.Entry<LinkSlot, IntegratedLink> entry : redstoneLinks.entrySet()) {
            CompoundTag linkTag = new CompoundTag();
            linkTag.putString("Slot", entry.getKey().name());

            DataResult<Tag> result = IntegratedLink.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), entry.getValue());
            result.ifSuccess(encoded -> linkTag.put("Data", encoded));
            linksTag.add(linkTag);
        }
        tag.put("RedstoneLinks", linksTag);
    }

    @Override
    protected void read(final CompoundTag tag, final HolderLookup.Provider registries, final boolean clientPacket) {
        super.read(tag, registries, clientPacket);

        deltaPitch = tag.getDouble("x_angle");
        deltaYaw = tag.getDouble("z_angle");
        deadzoneDeciDeg = tag.getInt("dz_angle");

        if (tag.contains("RedstoneLinks", Tag.TAG_LIST)) {
            ListTag linksTag = tag.getList("RedstoneLinks", Tag.TAG_COMPOUND);

            newRedstoneLinks = new EnumMap<>(LinkSlot.class);
            for (int i = 0; i < linksTag.size(); i++) {
                CompoundTag linkTag = linksTag.getCompound(i);
                LinkSlot slot = LinkSlot.valueOf(linkTag.getString("Slot"));

                DataResult<Pair<IntegratedLink, Tag>> result = IntegratedLink.CODEC.decode(registries.createSerializationContext(NbtOps.INSTANCE), linkTag.get("Data"));
                result.ifSuccess(decoded -> {
                    IntegratedLink link = decoded.getFirst();
                    link.setLocation(getBlockPos());
                    newRedstoneLinks.put(slot, link);
                });
            }
        }
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.literal("View Seeker");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int i, @NotNull Inventory inventory, @NotNull Player player) {
        return new ViewSeekerMenuCommon(SimMenuTypes.VIEW_SEEKER.get(), i, inventory, this);
    }

    public static class DeadzoneScrollValueBehaviour extends ScrollValueBehaviour {
        protected Function<Integer, String> formatter;
        protected int min = 0;
        protected int max = 100;
        private final ViewSeekerBlockEntity holdingBlock;

        public DeadzoneScrollValueBehaviour(final ViewSeekerBlockEntity be) {
            super(Component.translatable("viewcontrol.value.deadzone"), be, new ViewSeekerValueBox(0));
            withFormatter(formatter = v -> (float)v/10.f + Component.translatable("create.generic.unit.degrees")
                    .getString());
            holdingBlock = be;
            holdingBlock.deadzoneDeciDeg = 0;
        }

        @Override
        public ValueSettingsBoard createBoard(final Player player, final BlockHitResult hitResult) {
            final ImmutableList<Component> rows = ImmutableList.of(Component.translatable("viewcontrol.value.deadzone"));
            return new ValueSettingsBoard(label, max, 10, rows, new ValueSettingsFormatter(this::formatValue));
        }

        @Override
        public void setValueSettings(final Player player, final ValueSettings valueSetting, final boolean ctrlHeld) {
            final int value = max(0, valueSetting.value());
            if (!valueSetting.equals(this.getValueSettings()))
                playFeedbackSound(this);
            setValue(value);
            holdingBlock.boundPlayer = player;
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
            value = Mth.clamp(value, min, max);
            if (value == getValue())
                return;
            holdingBlock.deadzoneDeciDeg = value;
            blockEntity.setChanged();
            blockEntity.sendData();
        }

        @Override
        public String formatValue() {
            return formatter.apply(getValue());
        }
    }

    static class ViewSeekerValueBox extends ValueBoxTransform.Sided {
        private final int yIndex;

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
            final Vec3 offset = getLocalOffset(level, pos, state);

            if (offset == null)
                return false;

            return localHit.distanceTo(offset) < scale / 3.f;
        }

    }

    public void updateLinks(EnumMap<ViewSeekerBlockEntity.LinkSlot, IntegratedLink> links)
    {
        newRedstoneLinks = new EnumMap<>(LinkSlot.class);
        newRedstoneLinks.putAll(links);
    }

    public EnumMap<LinkSlot, IntegratedLink> getRedstoneLinks() {
        return redstoneLinks;
    }
}
