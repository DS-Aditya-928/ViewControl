package mod.ds928.viewcontrol.mixins;

import mod.ds928.viewcontrol.ViewControl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(com.simibubi.create.content.contraptions.actors.seat.SeatEntity.class)
public class SeatEntityMixin {

    @Inject(method = "onPassengerTurned", at = @At("HEAD"), cancellable = true)
    private void overrideOnPassengerTurned(Entity entity, CallbackInfo ci)
    {
        //ViewControl.LOGGER.info("Turned");
        ci.cancel();
    }
}
