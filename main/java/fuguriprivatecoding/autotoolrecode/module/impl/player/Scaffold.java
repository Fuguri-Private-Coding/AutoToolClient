package fuguriprivatecoding.autotoolrecode.module.impl.player;

import fuguriprivatecoding.autotoolrecode.event.Event;
import fuguriprivatecoding.autotoolrecode.event.events.player.*;
import fuguriprivatecoding.autotoolrecode.event.events.render.DrawBlockHighlightEvent;
import fuguriprivatecoding.autotoolrecode.event.events.render.Render3DEvent;
import fuguriprivatecoding.autotoolrecode.event.events.world.TickEvent;
import fuguriprivatecoding.autotoolrecode.handle.Player;
import fuguriprivatecoding.autotoolrecode.module.Category;
import fuguriprivatecoding.autotoolrecode.module.Module;
import fuguriprivatecoding.autotoolrecode.module.ModuleInfo;
import fuguriprivatecoding.autotoolrecode.module.impl.player.scaffold.RotData;
import fuguriprivatecoding.autotoolrecode.module.impl.player.scaffold.ScaffoldType;
import fuguriprivatecoding.autotoolrecode.setting.impl.*;
import fuguriprivatecoding.autotoolrecode.utils.math.MathUtils;
import fuguriprivatecoding.autotoolrecode.utils.math.RandomUtils;
import fuguriprivatecoding.autotoolrecode.utils.player.ItemUtils;
import fuguriprivatecoding.autotoolrecode.utils.player.PlayerUtils;
import fuguriprivatecoding.autotoolrecode.utils.player.distance.DistanceUtils;
import fuguriprivatecoding.autotoolrecode.utils.player.move.MoveUtils;
import fuguriprivatecoding.autotoolrecode.utils.render.RenderUtils;
import fuguriprivatecoding.autotoolrecode.utils.render.color.ColorUtils;
import fuguriprivatecoding.autotoolrecode.utils.render.shader.impl.BloomUtils;
import fuguriprivatecoding.autotoolrecode.utils.rotation.CameraRot;
import fuguriprivatecoding.autotoolrecode.utils.rotation.Rot;
import fuguriprivatecoding.autotoolrecode.utils.rotation.raytrace.RayCastUtils;
import fuguriprivatecoding.autotoolrecode.utils.value.Constants;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C0APacketAnimation;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.RayTrace;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;

@ModuleInfo(name = "Scaffold", category = Category.PLAYER, description = "Позволяет ХАЛЯЛЬНО строится.")
public class Scaffold extends Module {

    private final Mode rotMode = new Mode("RotationMode", this)
            .addModes("TellyBridge", "Normal")
            .setMode("Normal");

    private final BooleanSupplier tellyVisible = () -> rotMode.is("TellyBridge");
    private final BooleanSupplier normalVisible = () -> rotMode.is("Normal");

    private final DoubleSlider yawSpeed = new DoubleSlider("YawSpeed", this, 0,180,90,1);
    private final DoubleSlider pitchSpeed = new DoubleSlider("PitchSpeed", this, 0,180,90,1);

    private final DoubleSlider yawClutchSpeed = new DoubleSlider("YawClutchSpeed", this, normalVisible, 0,180,90,1);
    private final DoubleSlider pitchClutchSpeed = new DoubleSlider("PitchClutchSpeed", this, normalVisible, 0,180,90,1);

    private final DoubleSlider pitchCorrectionSearchRange = new DoubleSlider("PitchCorrectionSearchRange", this, 0,90,90,0.1f);
    private final FloatSetting pitchCorrectionMinStep = new FloatSetting("PitchCorrectionMinStep", this, 0.3f, 10, 1f, 0.01f);

    private final CheckBox sortYawOffset = new CheckBox("SortYawOffset", this, tellyVisible);
    private final DoubleSlider yawOffset = new DoubleSlider("YawOffset", this, () -> sortYawOffset.isToggled() || normalVisible.getAsBoolean(), 0, 90, 45, 0.1f);

    private final MultiMode removeSwing = new MultiMode("RemoveSwing", this)
        .addModes("On Client", "On Server")
        ;

    private final Mode sprintMode = new Mode("SprintMode", this)
        .addModes("None", "Legit", "JumpSprint", "AllDirection")
        .setMode("Legit")
        ;

    private final CheckBox sprintJumpOnGround = new CheckBox("SprintJumpOnGround", this, () -> sprintMode.is("JumpSprint"));

    private final IntegerSetting sprintTicksAfterGround = new IntegerSetting("SpringTicksAfterGround", this, () -> sprintMode.is("JumpSprint") && sprintJumpOnGround.isToggled(), 1, 10, 1);

    private final CheckBox startAtEdge = new CheckBox("StartAtEdge", this, normalVisible, false);
    private final FloatSetting startEdgeOffset = new FloatSetting("StartEdgeOffset", this, () -> normalVisible.getAsBoolean() && startAtEdge.isToggled(), -0.1f,0.1f,0.05f, 0.01f);

    private final CheckBox rotateWithMovement = new CheckBox("RotateWithMovement", this);
    private final CheckBox strictYaw = new CheckBox("StrictYaw", this);

    private final CheckBox clutch = new CheckBox("Clutch", this, normalVisible);

    private final FloatSetting minDistanceToClutch = new FloatSetting("MinDistanceToClutch", this, () -> normalVisible.getAsBoolean() && clutch.isToggled(), 3, 6, 3.7f, 0.1f);

    private final CheckBox speedTelly = new CheckBox("SpeedTelly", this, tellyVisible, true);
    private final DoubleSlider airTicks = new DoubleSlider("AirTicks", this, () -> tellyVisible.getAsBoolean() && !speedTelly.isToggled(), 0,10,3,1);

    private final CheckBox flick = new CheckBox("Flick", this, tellyVisible, false);

    private final CheckBox sameY = new CheckBox("SameY", this, true);

    private final MultiMode sneakIf = new MultiMode("SneakIf", this, normalVisible)
        .addModes("Rotate", "ZeroBlocks", "NinjaBridge");
    
    private final FloatSetting minDeltaToSneak = new FloatSetting("MinDeltaToSneak", this, () -> sneakIf.get("Rotate") && normalVisible.getAsBoolean(), 0, 10, 2, 0.1f);
    private final CheckBox sneakIfRotateWithClutch = new CheckBox("SneakIfRotateWithClutch", this, () -> sneakIf.get("Rotate") && normalVisible.getAsBoolean());
    private final CheckBox sneakIfNinjaBridgeWithClutch = new CheckBox("SneakIfNinjaBridgeWithClutch", this, () -> sneakIf.get("NinjaBridge") && normalVisible.getAsBoolean());

    private final FloatSetting edgeOffset = new FloatSetting("EdgeOffset", this, () -> normalVisible.getAsBoolean() && sneakIf.get("NinjaBridge"), -0.1f,0.1f,0.05f, 0.01f);

    private final CheckBox render = new CheckBox("Render", this, true);
    private final ColorSetting color = new ColorSetting("Color", this);

    private final CheckBox glow = new CheckBox("Glow", this);
    private final ColorSetting glowColor = new ColorSetting("GlowColor", this, glow::isToggled);

    private Rot rotation = Constants.ROT_ZERO, lastRotation = Constants.ROT_ZERO, lastDelta = Constants.ROT_ZERO;

    private BlockPos targetBlock = Constants.BlOCKPOS_ZERO;

    private ScaffoldType type = ScaffoldType.NONACTIVE;

    private int currentAirTicks = 0;

    private float yawOffsetValue = 45f;

    @Override
    public void onToggle(boolean toggled) {
        if (toggled) {
            yawOffsetValue = (float) yawOffset.getRandomizedDoubleValue();
        } else {
            resetValues();
        }
    }

    @Override
    public void onEvent(Event event) {
        if (event instanceof TickEvent) {
            if (!yawOffset.in(yawOffsetValue)) yawOffsetValue = (float) yawOffset.getRandomizedDoubleValue();
            targetBlock = PlayerUtils.getPossibleBlockPos();
            switch (type) {
                case ACTIVE -> rotate();
                case NONACTIVE -> updateScaffoldType();
            }
        }

        if (event instanceof BestClickTimingEvent) {
            if (mc.thePlayer.isUsingItem()) mc.thePlayer.clearItemInUse();

            int slot = ItemUtils.findBlockInHotBar();

            if (mc.thePlayer.inventory.currentItem != slot && slot != -1) {
                mc.thePlayer.inventory.currentItem = slot;
            }

            if (type == ScaffoldType.ACTIVE) click();
        }

        if (event instanceof DrawBlockHighlightEvent e) {
            e.cancel();
        }

        if (event instanceof Render3DEvent && targetBlock != null && render.isToggled()) {
            RenderUtils.start3D();

            if (glow.isToggled()) {
                BloomUtils.startWrite();
                RenderUtils.drawBlockESP(targetBlock, glowColor.getFadedColor());
                BloomUtils.stopWrite();
            }
            RenderUtils.drawBlockESP(targetBlock, color.getFadedColor());

            ColorUtils.resetColor();
            RenderUtils.stop3D();
        }

        if (event instanceof MoveEvent e) {
            MoveUtils.moveFix(e, MoveUtils.getDirection(getMoveYaw(strictYaw.isToggled()), e.getForward(), e.getStrafe()));
        }

        if (event instanceof MoveButtonEvent e) {
            if (rotMode.is("Normal")) {
                if (sneakIf.get("Rotate") && lastDelta.lengthFloat() > minDeltaToSneak.getValue()) {
                    if (!isClutch() || sneakIfRotateWithClutch.isToggled()) {
                        e.setSneak(true);
                    }
                }

                if (sneakIf.get("ZeroBlocks") && ItemUtils.findBlockInHotBar() == -1) e.setSneak(true);

                if (sneakIf.get("NinjaBridge")) {
                    if (!isClutch() || sneakIfNinjaBridgeWithClutch.isToggled()) {
                        BlockPos pos = MoveUtils.getDirectionalBlockPos(edgeOffset.getValue(), 0.5f);

                        if (mc.theWorld.isAirBlock(pos) && !needUp()) {
                            e.setSneak(true);
                        }
                    }
                }
            }
        }

        if (event instanceof SprintEvent e && type == ScaffoldType.ACTIVE) {
            switch (sprintMode.getMode()) {
                case "AllDirection" -> {
                    if (mc.thePlayer.onGround && !mc.gameSettings.keyBindJump.isKeyDown() && !mc.thePlayer.isSneaking() && MoveUtils.isMoving()) {
                        e.setSprinting(true);
                    }
                }

                case "JumpSprint" -> {
                    boolean sprint = mc.gameSettings.keyBindJump.isKeyDown() && MoveUtils.isMoving();
                    e.setSprinting(sprintJumpOnGround.isToggled() ? sprint && Player.getInstance().airTicks <= sprintTicksAfterGround.getValue() : sprint);
                }
                case "None" -> e.setSprinting(false);
            }
        }

        if (event instanceof JumpEvent e && type == ScaffoldType.ACTIVE) e.setYaw(getJumpYaw(strictYaw.isToggled(), rotateWithMovement.isToggled()));
        if (event instanceof ClickEvent e && (e.getButton() == ClickEvent.Button.RIGHT)) e.cancel();
    }

    private void click() {
        RayTrace hit = mc.rayTrace;

        boolean oneClick = true;

        ItemStack heldStack = mc.thePlayer.getHeldItem();

        if (heldStack != null && heldStack.getItem() instanceof ItemBlock itemblock) {
            if (!itemblock.canPlaceBlockOnSide(mc.theWorld, hit.getBlockPos(), hit.sideHit, mc.thePlayer, heldStack)) {
                oneClick = false;
            }
        }

        if (!oneClick || heldStack == null)
            return;

        if (!(heldStack.getItem() instanceof ItemBlock))
            return;

        if (hit.typeOfHit != RayTrace.RayType.BLOCK)
            return;

        BlockPos downPos = new BlockPos(mc.thePlayer.getPositionVector());

        if ((needUp() && hit.getBlockPos().getX() == downPos.getX() && hit.getBlockPos().getZ() == downPos.getZ()) || (isSameY(hit, sameY.isToggled()) && targetBlock.equals(hit.getBlockPos()))) {
            mc.rightClickMouse(false);

            if (!removeSwing.get("On Client")) mc.thePlayer.swingItemNoPacket();
            if (!removeSwing.get("On Server")) mc.thePlayer.sendQueue.addToSendQueue(new C0APacketAnimation());
        }
    }

    private void rotate() {
        float yaw = rotateWithMovement.isToggled()
            ? MoveUtils.getDir()
            : CameraRot.INST.getYaw();

        float roundedYaw = (float) MathUtils.round(MathHelper.wrapDegree(yaw + 180), 45);

        boolean isOnRightSide = MoveUtils.isOnRightSide(targetBlock, roundedYaw);

        float needYaw = strictYaw.isToggled() ? roundedYaw - 180 : yaw;

        boolean isDiagonally = MoveUtils.isMoveDiagonally(needYaw);
        float offset = isDiagonally ? 0 : isOnRightSide ? yawOffsetValue : -yawOffsetValue;

        switch (rotMode.getMode()) {
            case "TellyBridge" -> {
                if (isTelly(speedTelly.isToggled(), currentAirTicks)) {
                    currentAirTicks = airTicks.getRandomizedIntValue();
                    float pitch = Math.clamp(CameraRot.INST.getPitch(), 15, 90) + RandomUtils.nextFloat(-1f, 1f);

                    rotation = new Rot(needYaw, pitch);
                } else {
                    rotation = getBestRotation(needYaw, offset, sortYawOffset.isToggled(), 5);
                }
            }

            case "Normal" -> {
                float rotYaw = MathHelper.wrapDegree(needYaw + 180 + offset);
                float rotPitch = needUp() ? 90 : getPitch(rotYaw, true);

                rotation = new Rot(rotYaw, rotPitch);
                RayTrace hit = RayCastUtils.rayCast(3f, 6f, rotation);

                if ((hit.typeOfHit != RayTrace.RayType.BLOCK || isClutch()) && clutch.isToggled()) {
                    rotation = getBestRotation(0, 0, false, 2);
                }
            }
        }

        Rot delta = mc.thePlayer.getRotations().deltaTo(rotation);
        Rot speed = getDeltaSpeed();

        delta = delta.limitedLine(speed);

        delta = delta.fixed();

        lastDelta = delta.copy();

        CameraRot.INST.setUnlocked(true);
        mc.thePlayer.moveRotation(delta);
    }

    private float getMoveYaw(boolean strictYaw) {
        float yaw = CameraRot.INST.getYaw();
        float roundedYaw = (float) MathUtils.round(MathHelper.wrapDegree(yaw), 45);

        return strictYaw ? roundedYaw : yaw;
    }

    private float getJumpYaw(boolean strictYaw, boolean rotateWithMovement) {
        float yaw = rotateWithMovement ? MoveUtils.getDir() : CameraRot.INST.getYaw();
        float roundedYaw = (float) MathUtils.round(MathHelper.wrapDegree(yaw), 45);

        float needYaw = strictYaw ? roundedYaw : yaw;

        return !sprintMode.is("JumpSprint") ? mc.thePlayer.rotationYaw : needYaw;
    }

    private boolean needUp() {
        return !MoveUtils.isMoving() && mc.gameSettings.keyBindJump.isKeyDown()
            && mc.thePlayer.motionX == 0 && mc.thePlayer.motionZ == 0;
    }

    private boolean isClutch() {
        return (Player.getInstance().isClutch() || DistanceUtils.getDistance(targetBlock) > minDistanceToClutch.getValue()) && clutch.isToggled();
    }

    private boolean isSameY(RayTrace mouse, boolean sameY) {
        if (sameY) {
            if (Mouse.isButtonDown(1)) return mouse.sideHit != EnumFacing.DOWN;
            return mouse.sideHit != EnumFacing.DOWN && mouse.sideHit != EnumFacing.UP;
        }
        return mouse.sideHit != EnumFacing.DOWN;
    }

    private boolean isTelly(boolean speedTelly, int airTicks) {
        if (!MoveUtils.isMoving())
            return false;

        if (mc.gameSettings.keyBindJump.isKeyDown()) {
            int currentAirTicks = (speedTelly ? 0 : airTicks);
            return mc.thePlayer.onGround || Player.getInstance().airTicks < currentAirTicks;
        }

        if (flick.isToggled()) {
            BlockPos pos = new BlockPos(mc.thePlayer.getPositionVector());
            return !mc.theWorld.isAirBlock(pos.add(0.0, -0.1, 0.0));
        }

        return false;
    }

    private void updateScaffoldType() {
        if (rotMode.is("Normal") && startAtEdge.isToggled()) {
            if (type != ScaffoldType.ACTIVE) {
                BlockPos pos = MoveUtils.getDirectionalBlockPos(startEdgeOffset.getValue(), 0.7f);
                if (mc.theWorld.isAirBlock(pos)) type = ScaffoldType.ACTIVE;
            }
        } else {
            type = ScaffoldType.ACTIVE;
        }
    }

    private Rot getDeltaSpeed() {
        Rot speed = Constants.ROT_ZERO;

        switch (rotMode.getMode()) {
            case "TellyBridge" -> {
                if (isTelly(speedTelly.isToggled(), currentAirTicks)) {
                    speed = Constants.ROT_MAX;
                } else {
                    speed.setYaw(yawSpeed.getRandomizedIntValue());
                    speed.setPitch(pitchSpeed.getRandomizedIntValue());
                }
            }

            case "Normal" -> {
                if (isClutch()) {
                    speed.setYaw(yawClutchSpeed.getRandomizedIntValue());
                    speed.setPitch(pitchClutchSpeed.getRandomizedIntValue());
                } else {
                    speed.setYaw(yawSpeed.getRandomizedIntValue());
                    speed.setPitch(pitchSpeed.getRandomizedIntValue());
                }
            }
        }

        return speed;
    }

    private float getPitch(float yaw, boolean handleMouse) {
        List<RotData> dataList = new ArrayList<>();

        float minPitch = (float) pitchCorrectionSearchRange.getMinValue();
        float maxPitch = (float) pitchCorrectionSearchRange.getMaxValue();
        float step = pitchCorrectionMinStep.getValue();

        for (float pitch = minPitch; pitch <= maxPitch; pitch += step) {
            Rot rot = new Rot(yaw, pitch);

            RayTrace hit = RayCastUtils.rayCast(0f, 12f, rot);

            if (hit != null) {
                RotData data = new RotData(rot, hit);
                if (isOverBlock(hit, targetBlock)) dataList.add(data);
            }
        }

        if (dataList.isEmpty()) return lastRotation.getPitch();

        dataList.sort(Comparator.comparingDouble(data -> Math.abs(mc.thePlayer.rotationPitch) - data.rotation().getPitch()));

        RotData rotData = dataList.getFirst();
        if (handleMouse) lastRotation = rotData.rotation();

        return rotData.rotation().getPitch();
    }


//    private float getPitch(float yaw, boolean handleMouse) {
//        if (targetBlock == null) return lastRotation.getPitch();
//
//        List<RotData> dataList = new ArrayList<>();
//        float step = 0.1f;
//
//        EnumFacing side = EnumFacing.getFacingFromVector(
//            (float) (mc.thePlayer.posX - (targetBlock.getX() + 0.5)),
//            0f,
//            (float) (mc.thePlayer.posZ - (targetBlock.getZ() + 0.5))
//        );
//
//        Vec3 upPoint = getFacePoint(targetBlock, side, true);
//        Vec3 downPoint = getFacePoint(targetBlock, side, false);
//
//        float upRotation = RotUtils.getRotationToPoint(upPoint).getPitch();
//        float downRotation = RotUtils.getRotationToPoint(downPoint).getPitch();
//
//        if (upRotation )
//
//        for (float pitch = upRotation; pitch <= downRotation; pitch += step) {
//            Rot rot = new Rot(yaw, pitch);
//
//            RayTrace hit = RayCastUtils.rayCast(0f, 12f, rot);
//
//            if (hit != null) {
//                RotData data = new RotData(rot, hit);
//                if (isOverBlock(hit, targetBlock)) dataList.add(data);
//            }
//        }
//
//        if (dataList.isEmpty()) return lastRotation.getPitch();
//
//        dataList.sort(Comparator.comparingDouble(data -> Math.abs(mc.thePlayer.rotationPitch) - data.rotation().getPitch()));
//
//        RotData rotData = dataList.getFirst();
//        if (handleMouse) lastRotation = rotData.rotation();
//
//        return rotData.rotation().getPitch();
//    }
//
//    private Vec3 getFacePoint(BlockPos pos, EnumFacing side, boolean top) {
//        double x = pos.getX() + 0.5;
//        double y = pos.getY() + (top ? 1 : 0);
//        double z = pos.getZ() + 0.5;
//
//        switch (side) {
//            case DOWN -> y = pos.getY();
//            case UP -> y = pos.getY() + 1;
//            case NORTH -> z = pos.getZ();
//            case SOUTH -> z = pos.getZ() + 1;
//            case WEST -> x = pos.getX();
//            case EAST -> x = pos.getX() + 1;
//        }
//
//        return new Vec3(x, y, z);
//    }
//
//    private Vec3 getFaceSidePoint(BlockPos pos, EnumFacing side, boolean right) {
//        double x = pos.getX() + 0.5;
//        double z = pos.getZ() + 0.5;
//
//        if (side.getFrontOffsetX() != 0) x = pos.getX() + (side.getFrontOffsetX() > 0 ? 1 : 0);
//        if (side.getFrontOffsetZ() != 0) z = pos.getZ() + (side.getFrontOffsetZ() > 0 ? 1 : 0);
//
//        double rx = side.getFrontOffsetZ();
//        double rz = -side.getFrontOffsetX();
//
//        if (!right) {
//            rx = -rx;
//            rz = -rz;
//        }
//
//        x += 0.5 * rx;
//        z += 0.5 * rz;
//
//        double y = pos.getY() + (side.getAxis() == EnumFacing.Axis.Y ? 1 : 0.5);
//
//        return new Vec3(x, y, z);
//    }

    private Rot getBestRotation(float yawOffset, float offset, boolean sortOffset, float step) {
        List<RotData> validRotations = new ArrayList<>();

        float finalOffsetYaw = yawOffset - 180 + offset;

        for (float possibleYaw = 0; possibleYaw < 360; possibleYaw += step) {
            float yaw = MathHelper.wrapDegree(possibleYaw);
            float pitch = getPitch(yaw, false);

            Rot rot = new Rot(yaw, pitch);

            RayTrace hit = RayCastUtils.rayCast(0, 12f, rot);

            if (hit != null) {
                RotData data = new RotData(rot, hit);
                if (isOverBlock(hit, targetBlock)) validRotations.add(data);
            }
        }

        if (validRotations.isEmpty()) {
            if (sortOffset) lastRotation = new Rot(finalOffsetYaw, mc.thePlayer.rotationPitch);
            return lastRotation;
        }

        validRotations.sort(Comparator.comparingDouble(data -> {
            double sortYawOffset = sortOffset ? finalOffsetYaw : mc.thePlayer.rotationYaw;
            double sortDistance = sortOffset ? 0 : DistanceUtils.getDistance(data.hit().hitVec) * 50;

            double yawDiff = MathHelper.wrapDegree(sortYawOffset - data.rotation().getYaw());
            double pitchDiff = Math.abs(mc.thePlayer.rotationPitch - data.rotation().getPitch());

            return Math.hypot(yawDiff, pitchDiff) + sortDistance;
        }));

        return lastRotation = validRotations.getFirst().rotation();
    }

    private boolean isOverBlock(RayTrace hit, BlockPos targetBlock) {
        return hit.typeOfHit == RayTrace.RayType.BLOCK && hit.hitVec.yCoord <= mc.thePlayer.posY && hit.getBlockPos().equals(targetBlock) && hit.sideHit != EnumFacing.DOWN;
    }

    private void resetValues() {
        mc.thePlayer.inventory.currentItem = mc.thePlayer.inventory.fakeCurrentItem;
        CameraRot.INST.setWillChange(false);

        targetBlock = null;
        lastDelta = Constants.ROT_ZERO;
        type = ScaffoldType.NONACTIVE;
    }
}