package ivorius.psychedelicraft.client.rendering;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import org.lwjgl.opengl.GL11;

import java.util.Random;

/** A render-only offset, owned by the current view entity's renderer while weightless. */
final class DriftingCamera
{
    private static final Vec3 ZERO = Vec3.createVectorHelper(0, 0, 0);
    private final Random random = new Random();
    private Vec3 position = ZERO, velocity = ZERO;
    private Vec3 offset = ZERO, previousOffset = ZERO;
    private Vec3 angles = ZERO, rotation = ZERO, previousRotation = ZERO;
    private double accelerationX, accelerationY, accelerationZ;
    private boolean detached;

    private static Vec3 scale(Vec3 vector, double amount)
    {
        return Vec3.createVectorHelper(vector.xCoord * amount, vector.yCoord * amount, vector.zCoord * amount);
    }

    void tick(float intensity, int age, int playerAge, double motionX, double motionZ)
    {
        previousOffset = offset;
        previousRotation = rotation;
        double weight = intensity * Math.sin(age / 100.0);
        double distanceSquared = position.dotProduct(position);
        velocity = velocity.addVector(accelerationX - Math.max(-0.2, Math.min(0.2, motionX * 0.001)),
                accelerationY - 0.03, accelerationZ - Math.max(-0.2, Math.min(0.2, motionZ * 0.001)));
        if (distanceSquared > 10)
        {
            accelerationX = accelerationZ = 0;
            accelerationY = -0.5 / distanceSquared - 0.0001;
        }
        else
        {
            accelerationY = 0;
            if (random.nextFloat() < 0.02)
                accelerationX = Math.sin((random.nextFloat() - 0.5) * weight * 2 * Math.PI) * random.nextFloat() / 3;
            else if (random.nextFloat() < 0.02)
                accelerationZ = Math.cos((random.nextFloat() - 0.5) * weight * 2 * Math.PI) * random.nextFloat() / 3;
        }

        // Prevent a long downward phase at eye level from storing up a sudden launch.
        double speed = velocity.lengthVector();
        if (speed > 0.5)
            velocity = scale(velocity, 0.5 / speed);
        position = position.addVector(velocity.xCoord * weight, velocity.yCoord * weight, velocity.zCoord * weight);
        position.yCoord = Math.min(position.yCoord, 0);
        distanceSquared = position.dotProduct(position);
        velocity = scale(velocity, 0.999 / Math.max(1, distanceSquared / 10));
        if (distanceSquared > 16)
            position = scale(position, 4 / Math.sqrt(distanceSquared));
        offset = scale(position, intensity);
        angles = angles.addVector(0.001 * Math.sin(playerAge / 200.0),
                0.001 * Math.sin(playerAge / 300.0), 0.001 * Math.sin(playerAge / 400.0));
        rotation = scale(angles, intensity);
    }

    boolean isDetached()
    {
        return detached;
    }

    private static double lerp(double from, double to, float delta)
    {
        return from + (to - from) * delta;
    }

    Vec3 offsetAt(float delta)
    {
        return Vec3.createVectorHelper(lerp(previousOffset.xCoord, offset.xCoord, delta),
                lerp(previousOffset.yCoord, offset.yCoord, delta), lerp(previousOffset.zCoord, offset.zCoord, delta));
    }

    void apply(EntityLivingBase entity, float delta)
    {
        Vec3 translation = offsetAt(delta);
        Vec3 eye = Vec3.createVectorHelper(lerp(entity.prevPosX, entity.posX, delta),
                lerp(entity.prevPosY, entity.posY, delta) - entity.yOffset + 1.62,
                lerp(entity.prevPosZ, entity.posZ, delta));
        MovingObjectPosition hit = entity.worldObj.rayTraceBlocks(eye,
                eye.addVector(-translation.xCoord, -translation.yCoord, -translation.zCoord));
        double distance = translation.lengthVector();
        if (hit != null && distance > 0)
            translation = scale(translation, Math.max(0, eye.distanceTo(hit.hitVec) - 0.15) / distance);
        detached = translation.dotProduct(translation) > 0.25;

        // orientCamera runs at the start of the world matrix. Conjugate the drift by the
        // view rotation so looking around does not rotate the offset around the player.
        boolean front = Minecraft.getMinecraft().gameSettings.thirdPersonView == 2;
        double pitch = lerp(entity.prevRotationPitch, entity.rotationPitch, delta) * (front ? -1 : 1);
        double yaw = lerp(entity.prevRotationYaw, entity.rotationYaw, delta) + (front ? 0 : 180);
        GL11.glRotated(pitch, 1, 0, 0);
        GL11.glRotated(yaw, 0, 1, 0);
        GL11.glTranslated(translation.xCoord, translation.yCoord, translation.zCoord);
        GL11.glRotated(Math.toDegrees(lerp(previousRotation.xCoord, rotation.xCoord, delta)), 1, 0, 0);
        GL11.glRotated(Math.toDegrees(lerp(previousRotation.yCoord, rotation.yCoord, delta)), 0, 1, 0);
        GL11.glRotated(Math.toDegrees(lerp(previousRotation.zCoord, rotation.zCoord, delta)), 0, 0, 1);
        GL11.glRotated(-yaw, 0, 1, 0);
        GL11.glRotated(-pitch, 1, 0, 0);
    }
}
