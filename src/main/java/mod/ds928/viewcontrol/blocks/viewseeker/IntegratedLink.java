package mod.ds928.viewcontrol.blocks.viewseeker;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.Create;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler;
import mod.ds928.viewcontrol.ViewControl;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class IntegratedLink implements IRedstoneLinkable {

    public static final Codec<IntegratedLink> CODEC = RecordCodecBuilder.create((instance) ->
            instance.group(ItemStack.OPTIONAL_CODEC.fieldOf("FirstItem")
                                    .forGetter(IntegratedLink::getFirstAsItemStack),
                            ItemStack.OPTIONAL_CODEC.fieldOf("SecondItem")
                                    .forGetter(IntegratedLink::getSecondAsItemStack),
                            Codec.STRING.fieldOf("LinkID").forGetter(IntegratedLink::getLinkID))
                    .apply(instance, IntegratedLink::createFromCodec));

    public static final StreamCodec<RegistryFriendlyByteBuf, IntegratedLink> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC, IntegratedLink::getFirstAsItemStack,
            ItemStack.OPTIONAL_STREAM_CODEC, IntegratedLink::getSecondAsItemStack,
            ByteBufCodecs.STRING_UTF8, IntegratedLink::getLinkID,
            IntegratedLink::createFromCodec);


    public final String linkID;

    private final RedstoneLinkNetworkHandler.Frequency first;
    private final RedstoneLinkNetworkHandler.Frequency second;

    private int strength = 0;
    private BlockPos pos;

    public IntegratedLink(RedstoneLinkNetworkHandler.Frequency first, RedstoneLinkNetworkHandler.Frequency second, final String linkID, final BlockPos pos) {
        if (first == null) {
            first = RedstoneLinkNetworkHandler.Frequency.EMPTY;
        }

        if (second == null) {
            second = RedstoneLinkNetworkHandler.Frequency.EMPTY;
        }

        this.first = first;
        this.second = second;

        this.pos = pos;

        this.linkID = linkID;
    }

    private IntegratedLink(final RedstoneLinkNetworkHandler.Frequency first, final RedstoneLinkNetworkHandler.Frequency second, final String linkID) {
        this(first, second, linkID, null);
    }

    public static IntegratedLink createFromCodec(final ItemStack first, final ItemStack second, final String linkID) {
        final RedstoneLinkNetworkHandler.Frequency firstFreq = RedstoneLinkNetworkHandler.Frequency.of(first);
        final RedstoneLinkNetworkHandler.Frequency secondFreq = RedstoneLinkNetworkHandler.Frequency.of(second);
        return new IntegratedLink(firstFreq, secondFreq, linkID);
    }

    private static Optional<Item> mapItem(final Item item) {
        return item == Items.AIR ? Optional.empty() : Optional.of(item);
    }

    private static @NotNull Item mapOptional(final Optional<Item> optional) {
        return optional.orElse(Items.AIR);
    }

    public Couple<RedstoneLinkNetworkHandler.Frequency> getAsCouple() {
        return Couple.create(this.first, this.second);
    }

    public String getLinkID() {
        return this.linkID;
    }

    public RedstoneLinkNetworkHandler.Frequency getFirst() {
        return this.first;
    }

    public ItemStack getFirstAsItemStack() {
        return this.getFirst().getStack();
    }

    private Item getFirstItem() {
        return this.getFirstAsItemStack().getItem();
    }

    public RedstoneLinkNetworkHandler.Frequency getSecond() {
        return this.second;
    }

    public ItemStack getSecondAsItemStack() {
        return this.getSecond().getStack();
    }

    private Item getSecondItem() {
        return this.getSecondAsItemStack().getItem();
    }

    // redstone link functionality
    @Override
    public int getTransmittedStrength() {
        return this.strength;
    }

    @Override
    public void setReceivedStrength(final int i) {
    }

    @Override
    public boolean isListening() {
        return false;
    }

    @Override
    public boolean isAlive() {
        return true;
    }

    @Override
    public Couple<RedstoneLinkNetworkHandler.Frequency> getNetworkKey() {
        return this.getAsCouple();
    }

    @Override
    public BlockPos getLocation() {
        return this.pos;
    }

    public void setLocation(final BlockPos newPos) {
        this.pos = newPos;
    }

    public void updateStrength(Level level, int x)
    {
        this.strength = x;
        Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(level, this);
    }
}