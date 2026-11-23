package fuguriprivatecoding.autotoolrecode.utils.packet;

import fuguriprivatecoding.autotoolrecode.event.Event;
import fuguriprivatecoding.autotoolrecode.event.EventListener;
import fuguriprivatecoding.autotoolrecode.event.events.world.PacketEvent;
import fuguriprivatecoding.autotoolrecode.event.events.world.TickEvent;
import fuguriprivatecoding.autotoolrecode.utils.Utils;
import fuguriprivatecoding.autotoolrecode.utils.interfaces.Imports;
import lombok.Getter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S0CPacketSpawnPlayer;
import net.minecraft.network.play.server.S14PacketEntity;
import net.minecraft.network.play.server.S18PacketEntityTeleport;
import net.minecraft.util.MathHelper;

public class PositionResolverComponent implements Imports, EventListener {

    @Getter
    private static final PositionResolverComponent instance = new PositionResolverComponent();

    public void init() {
        registerToEvents();
    }

    @Override
    public void onEvent(Event event) {
        if (event instanceof PacketEvent e) {
            Packet<?> packet = e.getPacket();

            switch (packet) {
                case S0CPacketSpawnPlayer s0c when mc.theWorld.getEntityByID(s0c.getEntityID()) instanceof EntityLivingBase entity -> {
                    entity.realPosX = s0c.getX() / 32d;
                    entity.realPosY = s0c.getY() / 32d;
                    entity.realPosZ = s0c.getZ() / 32d;
                    entity.realRotYaw = (s0c.getYaw() * 360) / 256d;
                    entity.realRotPitch = (s0c.getPitch() * 360) / 256d;
                    entity.newPosRotationIncrements$tracker = 1;
                }

                case S18PacketEntityTeleport s18 when mc.theWorld.getEntityByID(s18.getEntityId()) instanceof EntityLivingBase entity -> {
                    double x = s18.getX() / 32d;
                    double y = s18.getY() / 32d;
                    double z = s18.getZ() / 32d;
                    float yaw = (s18.getYaw() * 360) / 256f;
                    float pitch = (s18.getPitch() * 360) / 256f;

                    if (Math.abs(entity.posX - x) < 0.03125D && Math.abs(entity.posY - y) < 0.015625D && Math.abs(entity.posZ - z) < 0.03125D) {
                        entity.newPosX$tracker = entity.posX;
                        entity.newPosY$tracker = entity.posY;
                        entity.newPosZ$tracker = entity.posZ;
                    } else {
                        entity.newPosX$tracker = x;
                        entity.newPosY$tracker = y;
                        entity.newPosZ$tracker = z;
                    }

                    entity.newRotationYaw$tracker = yaw;
                    entity.newRotationPitch$tracker = pitch;
                    entity.newPosRotationIncrements$tracker = 3;
                }

                case S14PacketEntity s14 when s14.getEntity(mc.theWorld) instanceof EntityLivingBase entity -> {
                    entity.newPosX$tracker += s14.getPositionX() / 32d;
                    entity.newPosY$tracker += s14.getPositionY() / 32d;
                    entity.newPosZ$tracker += s14.getPositionZ() / 32d;
                    entity.newRotationYaw$tracker = s14.changedRotation() ? (s14.getYaw() * 360) / 256f : entity.rotationYaw;
                    entity.newRotationPitch$tracker = s14.changedRotation() ? (s14.getPitch() * 360) / 256f : entity.rotationPitch;
                    entity.newPosRotationIncrements$tracker = 3;
                }
                default -> {}
            }
        }

        if (event instanceof TickEvent) {
            for (Entity entity : mc.theWorld.loadedEntityList) {
                if (!(entity instanceof EntityLivingBase entityLivingBase))
                    continue;

                entityLivingBase.lastTickRealPosX = entityLivingBase.realPosX;
                entityLivingBase.lastTickRealPosY = entityLivingBase.realPosY;
                entityLivingBase.lastTickRealPosZ = entityLivingBase.realPosZ;
                entityLivingBase.lastTickRealRotYaw = entityLivingBase.realRotYaw;
                entityLivingBase.lastTickRealRotPitch = entityLivingBase.realRotPitch;

                if (entityLivingBase.newPosRotationIncrements$tracker > 0) {
                    entityLivingBase.realPosX += (entityLivingBase.newPosX$tracker - entityLivingBase.realPosX) / entityLivingBase.newPosRotationIncrements$tracker;
                    entityLivingBase.realPosY += (entityLivingBase.newPosY$tracker - entityLivingBase.realPosY) / entityLivingBase.newPosRotationIncrements$tracker;
                    entityLivingBase.realPosZ += (entityLivingBase.newPosZ$tracker - entityLivingBase.realPosZ) / entityLivingBase.newPosRotationIncrements$tracker;
                    entityLivingBase.realRotYaw += MathHelper.wrapDegree(entityLivingBase.newRotationYaw$tracker - entityLivingBase.realRotYaw) / entityLivingBase.newPosRotationIncrements$tracker;
                    entityLivingBase.realRotPitch += (entityLivingBase.newRotationPitch$tracker - entityLivingBase.realRotPitch) / entityLivingBase.newPosRotationIncrements$tracker;
                    --entityLivingBase.newPosRotationIncrements$tracker;
                }
            }
        }
    }

    @Override
    public boolean shouldListenEvents() {
        return Utils.nullCheck();
    }
}