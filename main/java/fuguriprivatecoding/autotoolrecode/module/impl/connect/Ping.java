package fuguriprivatecoding.autotoolrecode.module.impl.connect;

import fuguriprivatecoding.autotoolrecode.event.Event;
import fuguriprivatecoding.autotoolrecode.event.PacketDirection;
import fuguriprivatecoding.autotoolrecode.event.events.RunGameLoopEvent;
import fuguriprivatecoding.autotoolrecode.event.events.render.Render3DEvent;
import fuguriprivatecoding.autotoolrecode.event.events.world.PacketEvent;
import fuguriprivatecoding.autotoolrecode.event.events.world.TickEvent;
import fuguriprivatecoding.autotoolrecode.event.events.world.WorldChangeEvent;
import fuguriprivatecoding.autotoolrecode.module.Category;
import fuguriprivatecoding.autotoolrecode.module.Module;
import fuguriprivatecoding.autotoolrecode.module.ModuleInfo;
import fuguriprivatecoding.autotoolrecode.module.Modules;
import fuguriprivatecoding.autotoolrecode.module.impl.player.Scaffold;
import fuguriprivatecoding.autotoolrecode.setting.impl.*;
import fuguriprivatecoding.autotoolrecode.utils.packet.PacketUtils;
import fuguriprivatecoding.autotoolrecode.utils.player.distance.DistanceUtils;
import fuguriprivatecoding.autotoolrecode.utils.render.RenderUtils;
import fuguriprivatecoding.autotoolrecode.utils.render.shader.impl.BloomUtils;
import fuguriprivatecoding.autotoolrecode.utils.rotation.RotUtils;
import fuguriprivatecoding.autotoolrecode.utils.target.TargetFinder;
import fuguriprivatecoding.autotoolrecode.utils.target.TargetStorage;
import fuguriprivatecoding.autotoolrecode.utils.time.StopWatch;
import fuguriprivatecoding.autotoolrecode.utils.time.TimedVar;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemEnderPearl;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemStack;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.*;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

@ModuleInfo(name = "Ping", category = Category.CONNECTION, description = "Задерживает пакеты для получения преимущевства.")
public class Ping extends Module {

    final DoubleSlider delay = new DoubleSlider("Delay", this, 0,1000,200,1);

    private final MultiMode actions = new MultiMode("ActionsToReset", this)
        .addModes(
                "Attack", "SelfHurtTime", "Velocity", "Flag", "UsingItem", "UsingRod", "UsingPearl",
                "PlaceBlock", "ClickWindow", "Scaffold", "OpenedGui", "Distance", "ChatMessage", "ChangeWorld"
        );

    final FloatSetting distanceToReset = new FloatSetting("DistanceToReset", this, () -> actions.get("Distance"), 2.5f, 6f,3f,0.01f);
    final IntegerSetting distanceDelay = new IntegerSetting("DistanceDelay", this, () -> actions.get("Distance"),0, 1000, 0);

    final IntegerSetting attackDelay = new IntegerSetting("AttackDelay", this, () -> actions.get("Attack"),0, 1000, 0);
    final IntegerSetting selfHurtTimeDelay = new IntegerSetting("SelfHurtTimeDelay", this, () -> actions.get("SelfHurtTime"),0, 1000, 0);
    final IntegerSetting velocityDelay = new IntegerSetting("VelocityDelay", this, () -> actions.get("Velocity"),0, 1000, 0);
    final IntegerSetting flagDelay = new IntegerSetting("FlagDelay", this, () -> actions.get("Flag"),0, 1000, 0);
    final IntegerSetting usingItemDelay = new IntegerSetting("UsingItemDelay", this, () -> actions.get("UsingItem"),0, 1000, 0);
    final IntegerSetting usingRodDelay = new IntegerSetting("UsingRodDelay", this, () -> actions.get("UsingRod"),0, 1000, 0);
    final IntegerSetting usingPearlDelay = new IntegerSetting("UsingPearlDelay", this, () -> actions.get("UsingPearl"),0, 1000, 0);
    final IntegerSetting placeBlockDelay = new IntegerSetting("PlaceBlockDelay", this, () -> actions.get("PlaceBlock"),0, 1000, 0);
    final IntegerSetting clickWindowDelay = new IntegerSetting("ClickWindowDelay", this, () -> actions.get("ClickWindow"),0, 1000, 0);
    final IntegerSetting scaffoldDelay = new IntegerSetting("ScaffoldDelay", this, () -> actions.get("Scaffold"),0, 1000, 0);
    final IntegerSetting openedGuiDelay = new IntegerSetting("OpenedGuiDelay", this, () -> actions.get("OpenedGui"),0, 1000, 0);
    final IntegerSetting chatMessageDelay = new IntegerSetting("ChatMessageDelay", this, () -> actions.get("ChatMessage"),0, 1000, 0);
    final IntegerSetting changeWorldDelay = new IntegerSetting("ChangeWorldDelay", this, () -> actions.get("ChangeWorld"),0, 1000, 0);

    private final Mode renderModes = new Mode("RenderMode", this)
            .addModes("Player", "HitBox", "OFF")
            .setMode("Player");

    BooleanSupplier renderBox = () -> (renderModes.getMode().equalsIgnoreCase("HitBox"));

    final ColorSetting color = new ColorSetting("Color", this, renderBox);
    final IntegerSetting lineWidth = new IntegerSetting("LineWidth", this, renderBox, 0,5,1);

    final CheckBox glow = new CheckBox("Glow", this);
    final ColorSetting glowColor = new ColorSetting("GlowColor", this);

    private int currentDelay = 50;
    private long resetDelay;

    private int lastMinDelay = 0;
    private int lastMaxDelay = 0;

    private final List<TimedVar<Packet<?>>> packetBuffer = new CopyOnWriteArrayList<>();
    private final List<TimedVar<Vec3>> posBuffer = new CopyOnWriteArrayList<>();

    Vec3 lastPos, currentPos;

    StopWatch delayTimer = new StopWatch();

    @Override
    public void onToggle(boolean toggled) {
        if (!toggled) {
            handle(true);
        }
    }

    @Override
    public void onEvent(Event event) {
        if (mc.thePlayer == null || mc.theWorld == null || mc.isIntegratedServerRunning()) return;
        switch (event) {
            case WorldChangeEvent _ when actions.get("ChangeWorld") -> reset(changeWorldDelay.getValue());

            case PacketEvent e -> {
                if (!delayTimer.reachedMS(resetDelay)) {
                    handle(true);
                    break;
                }

                Packet<?> packet = e.getPacket();
                onPacketReset(packet);

                if (e.getDirection() == PacketDirection.OUTGOING) {
                    e.cancel();
                    packetBuffer.add(new TimedVar<>(packet, System.currentTimeMillis()));
                    if (packet instanceof C03PacketPlayer c03 && c03.isMoving()) {
                        posBuffer.add(new TimedVar<>(c03.getPosVec(), System.currentTimeMillis()));
                    }
                }
            }

            case RunGameLoopEvent _ -> handle(false);

            case TickEvent _ -> {
                if ((mc.currentScreen instanceof GuiInventory || mc.currentScreen instanceof GuiChest) && actions.get("OpenedGui"))
                    reset(openedGuiDelay.getValue());

                if (actions.get("Scaffold") && Modules.getInstance().getModule(Scaffold.class).isToggled())
                    reset(scaffoldDelay.getValue());

                if (actions.get("SelfHurtTime") && mc.thePlayer.hurtTime != 0)
                    reset(selfHurtTimeDelay.getValue());

                if (actions.get("UsingItem") && mc.thePlayer.isUsingItem())
                    reset(usingItemDelay.getValue());

                boolean resetUpdateDelay = false;
                if (delay.getMaxValue() != lastMaxDelay) {
                    lastMaxDelay = (int) delay.getMaxValue();
                    resetUpdateDelay = true;
                }

                if (delay.getMinValue() != lastMinDelay) {
                    lastMinDelay = (int) delay.getMinValue();
                    resetUpdateDelay = true;
                }

                if (resetUpdateDelay) reset(100);

                if (actions.get("Distance")) {
                    List<EntityLivingBase> targets = TargetFinder.findTarget(8f, true, false, false, false);

                    if (targets != null) {
                        targets.sort(Comparator.comparingDouble(RotUtils::getFovToEntity));

                        EntityLivingBase storageTarget = TargetStorage.getTarget();
                        EntityLivingBase target = targets.getFirst();

                        if (storageTarget != null) {
                            target = storageTarget;
                        }

                        if (target != null && DistanceUtils.getDistance(target) <= distanceToReset.getValue()) {
                            reset(distanceDelay.getValue());
                        }
                    }
                }

                lastPos = currentPos;
                currentPos = posBuffer.isEmpty() ? mc.thePlayer.getPositionVector() : posBuffer.getFirst().getVar();
            }

            case Render3DEvent _ when !renderModes.is("OFF") -> {
                if (mc.gameSettings.thirdPersonView == 0 || lastPos == null || currentPos == null) {
                    return;
                }

                Vec3 pos = RenderUtils.getSmoothPos(lastPos, currentPos).subtract(RenderManager.getRenderPosition());
                switch (renderModes.getMode()) {
                    case "HitBox" -> {
                        RenderUtils.start3D();
                        Vec3 diff = pos.subtract(mc.thePlayer.getPositionVector());
                        AxisAlignedBB bb = mc.thePlayer.getExpandedBoundingBox().offset(diff);
                        if (glow.isToggled()) {
                            BloomUtils.startWrite();
                            RenderUtils.drawHitBox(bb, glowColor.getFadedColor(), lineWidth.getValue());
                            BloomUtils.stopWrite();
                        }
                        RenderUtils.drawHitBox(bb, color.getFadedColor(), lineWidth.getValue());
                        RenderUtils.stop3D();
                    }

                    case "Player" -> {
                        if (glow.isToggled()) {
                            BloomUtils.startWrite();
                            RenderUtils.renderPlayer(mc.thePlayer, pos, mc.thePlayer.rotationYawHead, mc.timer.renderPartialTicks, glowColor.getFadedColor());
                            BloomUtils.stopWrite();
                        }
                        RenderUtils.renderPlayer(mc.thePlayer, pos, mc.thePlayer.rotationYawHead, mc.timer.renderPartialTicks);
                    }
                }
            }
            default -> {}
        }
    }

    private void onPacketReset(Packet<?> packet) {
        switch (packet) {
            case C01PacketChatMessage _ when actions.get("ChatMessage") ->
                reset(chatMessageDelay.getValue());

            case C0EPacketClickWindow _ when actions.get("ClickWindow") ->
                reset(clickWindowDelay.getValue());

            case S08PacketPlayerPosLook _ when actions.get("Flag") ->
                reset(flagDelay.getValue());

            case C08PacketPlayerBlockPlacement c08 -> onItemUse(c08.getStack());

            case C02PacketUseEntity c02 when actions.get("Attack") && c02.getAction() == C02PacketUseEntity.Action.ATTACK ->
                reset(attackDelay.getValue());

            case S12PacketEntityVelocity s12 when actions.get("Velocity") && s12.getId() == mc.thePlayer.getEntityId() ->
                reset(velocityDelay.getValue());

            default -> {}
        }
    }

    private void onItemUse(ItemStack stack) {
        switch (stack.getItem()) {
            case ItemFishingRod _ when actions.get("UsingRod") -> reset(usingRodDelay.getValue());
            case ItemEnderPearl _ when actions.get("UsingPearl") -> reset(usingPearlDelay.getValue());
            default -> {
                if (actions.get("PlaceBlock"))
                    reset(placeBlockDelay.getValue());
            }
        }
    }

    private void handle(boolean clear) {
        if (packetBuffer.isEmpty()) return;

        packetBuffer.removeIf(packet -> {
            long packetTime = System.currentTimeMillis() - packet.getTime();
            if (packetTime >= currentDelay || clear) {
                PacketUtils.sendPacket(packet.getVar());
                return true;
            }

            return false;
        });
        posBuffer.removeIf(pos -> System.currentTimeMillis() - pos.getTime() >= currentDelay || clear);
    }

    private void reset(int time) {
        handle(true);
        delayTimer.reset();
        resetDelay = time;
        currentDelay = delay.getRandomizedIntValue();
    }
}
