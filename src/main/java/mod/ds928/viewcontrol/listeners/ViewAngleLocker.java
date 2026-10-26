package mod.ds928.viewcontrol.listeners;

import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import mod.ds928.viewcontrol.ViewControl;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec2;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;

@EventBusSubscriber(Dist.CLIENT)
public class ViewAngleLocker {

    public ViewAngleLocker(){};
    static Quaterniond prevSubRot = null;
    @SubscribeEvent
    public static void onCameraSetup(ViewportEvent.ComputeCameraAngles event) {
        //this code is client sided, so run comp logic here based on items in inventory.


        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            prevSubRot = null;
            return;
        }

        Entity ridingEntity = mc.player.getVehicle();
        if (ridingEntity == null) {
            prevSubRot = null;
            return;
        }

        SubLevel baseLevel = Sable.HELPER.getContaining(ridingEntity);
        if (baseLevel == null) {
            prevSubRot = null;
            return;
        }

        // 1. Get the smooth partial-tick interpolated orientation (NOT logicalPose)
        Quaterniondc liveQ = null;
        if (baseLevel instanceof ClientSubLevel cs) {
            liveQ = cs.renderPose().orientation();
        } else {
            liveQ = baseLevel.logicalPose().orientation();
        }

        // Ensure orientation exists and isn't a degenerate/null identity
        if (liveQ != null && (Math.abs(liveQ.w() - 1.0) > 1e-4
                || Math.abs(liveQ.x()) > 1e-4
                || Math.abs(liveQ.y()) > 1e-4
                || Math.abs(liveQ.z()) > 1e-4)) {

            Quaterniond currentQ = new Quaterniond(liveQ);

            // 2. Compute the smooth frame-to-frame delta in quaternion space
            if (prevSubRot != null) {
                // World delta rotation between previous frame and current frame
                Quaterniond deltaWorld = new Quaterniond(currentQ).mul(new Quaterniond(prevSubRot).invert());

                // Optional: If ridingEntity has a base yaw (like a seat), apply its local coordinate space
                float baseYaw = ridingEntity.getYRot();
                Quaterniond baseYawQ = new Quaterniond().rotationY(Math.toRadians(-baseYaw));
                Quaterniond seatQ = new Quaterniond(currentQ).mul(baseYawQ);

                // Conjugate into the entity's local coordinate space
                Quaterniond deltaLocal = new Quaterniond(seatQ).invert().mul(deltaWorld).mul(seatQ);

                // Extract small delta Euler angles (YXZ avoids gimbal-lock for micro-deltas)
                Vector3d deltaEuler = deltaLocal.getEulerAnglesYXZ(new Vector3d());
                float deltaYaw = (float) Math.toDegrees(deltaEuler.y);
                float deltaPitch = (float) Math.toDegrees(deltaEuler.x);

                // 3. Apply deltas to player look angles
                float newYaw = Mth.wrapDegrees(mc.player.getYRot() + deltaYaw);
                float newPitch = Mth.clamp(mc.player.getXRot() - deltaPitch, -90.0F, 90.0F);

                // Update player state
                mc.player.setYRot(newYaw);
                mc.player.setYHeadRot(newYaw);
                mc.player.setXRot(newPitch);

                // 4. Update the camera event (DO NOT overwrite yRotO / xRotO here)
                event.setYaw(newYaw);
                event.setPitch(newPitch);
            }

            prevSubRot = currentQ;
        } else {
            prevSubRot = null;
        }
    }
}