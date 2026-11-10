package mod.ds928.viewcontrol.blocks.viewseeker.network;

import mod.ds928.viewcontrol.ViewControl;
import mod.ds928.viewcontrol.blocks.viewseeker.IntegratedLink;
import mod.ds928.viewcontrol.blocks.viewseeker.ViewSeekerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

public record ViewSeekerLinksSyncPacket(BlockPos pos, EnumMap<ViewSeekerBlockEntity.LinkSlot, IntegratedLink> links) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ViewSeekerLinksSyncPacket> TYPE =
            new CustomPacketPayload.Type<>(Objects.requireNonNull(ResourceLocation.tryBuild(ViewControl.MODID, "view_seeker_links_sync")));

    public static final StreamCodec<RegistryFriendlyByteBuf, ViewSeekerLinksSyncPacket> STREAM_CODEC = StreamCodec.ofMember(
            ViewSeekerLinksSyncPacket::write, ViewSeekerLinksSyncPacket::new
    );

    public ViewSeekerLinksSyncPacket(RegistryFriendlyByteBuf buf) {
        this(buf.readBlockPos(), readLinks(buf));
    }

    private static EnumMap<ViewSeekerBlockEntity.LinkSlot, IntegratedLink> readLinks(RegistryFriendlyByteBuf buf) {
        EnumMap<ViewSeekerBlockEntity.LinkSlot, IntegratedLink> map = new EnumMap<>(ViewSeekerBlockEntity.LinkSlot.class);
        int size = buf.readVarInt();
        for (int i = 0; i < size; i++) {
            ViewSeekerBlockEntity.LinkSlot slot = buf.readEnum(ViewSeekerBlockEntity.LinkSlot.class);
            IntegratedLink link = IntegratedLink.STREAM_CODEC.decode(buf);
            map.put(slot, link);
        }
        return map;
    }

    public void write(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeVarInt(links.size());
        for (Map.Entry<ViewSeekerBlockEntity.LinkSlot, IntegratedLink> entry : links.entrySet()) {
            buf.writeEnum(entry.getKey());
            IntegratedLink.STREAM_CODEC.encode(buf, entry.getValue());
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player.level().getBlockEntity(this.pos) instanceof ViewSeekerBlockEntity be) {
                ViewControl.LOGGER.info("Handling packet");
                for (ViewSeekerBlockEntity.LinkSlot slot : ViewSeekerBlockEntity.LinkSlot.values()) {
                    ViewControl.LOGGER.info("{}, {}", this.links.get(slot).getFirst(), this.links.get(slot).getSecond());
                }

                this.links.values().forEach(link -> link.setLocation(this.pos));
                be.updateLinks(this.links);

                be.setChanged();
                assert be.getLevel() != null;
                be.getLevel().sendBlockUpdated(this.pos, be.getBlockState(), be.getBlockState(), 3);
            }
        });
    }
}