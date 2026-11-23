package fuguriprivatecoding.autotoolrecode.module.impl.legit;

import fuguriprivatecoding.autotoolrecode.event.Event;
import fuguriprivatecoding.autotoolrecode.event.events.player.MotionEvent;
import fuguriprivatecoding.autotoolrecode.module.Category;
import fuguriprivatecoding.autotoolrecode.module.Module;
import fuguriprivatecoding.autotoolrecode.module.ModuleInfo;
import fuguriprivatecoding.autotoolrecode.setting.impl.*;
import fuguriprivatecoding.autotoolrecode.utils.rotation.Rot;
import fuguriprivatecoding.autotoolrecode.utils.rotation.RotUtils;
import fuguriprivatecoding.autotoolrecode.utils.rotation.raytrace.RayCastUtils;
import fuguriprivatecoding.autotoolrecode.utils.target.TargetFinder;
import fuguriprivatecoding.autotoolrecode.utils.target.TargetStorage;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.RayTrace;
import org.lwjgl.input.Mouse;

import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;

@ModuleInfo(name = "AimAssist", category = Category.LEGIT, description = "Помощь в прицеливании.")
public class AimAssist extends Module {

    final Mode hitVec = new Mode("HitVec", this)
        .addModes("Best", "Nearest", "Head", "Body")
        .setMode("Body")
        ;

    final BooleanSupplier boxSize = () -> hitVec.is("Best") || hitVec.is("Nearest");
    final IntegerSetting hBoxSize = new IntegerSetting("HBoxSize", this, boxSize, 1, 100, 100);
    final IntegerSetting vBoxSize = new IntegerSetting("VBoxSize", this, boxSize, 1, 100, 100);

    private final MultiMode targets = new MultiMode("Targets", this)
        .addModes("Players", "Mobs", "Animals", "Villagers");

    DoubleSlider yawSpeed = new DoubleSlider("YawSpeed", this, 0, 20, 5, 0.1f);
    final CheckBox moveVertical = new CheckBox("MoveVertical", this, false);
    DoubleSlider pitchSpeed = new DoubleSlider("PitchSpeed", this, moveVertical::isToggled, 0, 20, 5, 0.1f);

    final CheckBox smartAim = new CheckBox("SmartAim", this, false);

    final FloatSetting distance = new FloatSetting("Distance", this, 3.0f, 12.0f, 6.0f, 0.1f) {};
    final IntegerSetting fov = new IntegerSetting("Fov", this, 10, 180, 35);

    final MultiMode workingWhile = new MultiMode("WorkingWhile", this)
        .addModes("MoveForward", "Sprinting", "MouseHolding")
        ;

    @Override
    public void onToggle(boolean toggled) {
        if (!toggled) {
            TargetStorage.setTarget(null);
        }
    }

    @Override
    public void onEvent(Event event) {
        if (event instanceof MotionEvent e && e.getType() == MotionEvent.Type.POST) {
            List<EntityLivingBase> entityList = TargetFinder.findTarget(distance.getValue(), targets.get("Players"), targets.get("Mobs"), targets.get("Animals"), targets.get("Villagers"));

            if (entityList != null) {
                entityList.sort(Comparator.comparingDouble(RotUtils::getFovToEntity));
                TargetStorage.setTarget(entityList.getFirst());
            } else {
                if (TargetStorage.getTarget() != null)
                    TargetStorage.setTarget(null);
            }

            EntityLivingBase target = TargetStorage.getTarget();

            if (target == null || mc.currentScreen != null) return;
            if (RotUtils.getFovToEntity(target) > fov.getValue()) return;

            if (workingWhile.get("MoveForward") && mc.thePlayer.moveForward <= 0) return;
            if (workingWhile.get("Sprinting") && !mc.thePlayer.isSprinting()) return;
            if (workingWhile.get("MouseHolding") && !Mouse.isButtonDown(0)) return;

            Rot lr = mc.thePlayer.getRotations();

            AxisAlignedBB box = RotUtils.getHitBox(target, hBoxSize.getValue(), vBoxSize.getValue());

            Rot needRot = getRotation(target, box);

            Rot speed = new Rot(
                yawSpeed.getRandomizedIntValue(),
                moveVertical.isToggled() ? pitchSpeed.getRandomizedIntValue() : 0
            );

            if (needRot != null) {
                Rot delta = lr.deltaTo(needRot);

                delta = delta.limitedLine(speed);
                delta = delta.fixed();

                mc.thePlayer.moveRotation(delta);
            }
        }
    }

    private Rot getRotation(EntityLivingBase target, AxisAlignedBB box) {
        Rot needRot = switch (hitVec.getMode()) {
            case "Best" -> RotUtils.getBestRotation(box);
            case "Nearest" -> RotUtils.getNearestRotation(mc.thePlayer.getRotations(), box);
            case "Head" -> RotUtils.getRotationToPoint(target.getPositionEyes(1f));
            case "Body" -> RotUtils.getRotationToPoint(target.getPositionVector().addVector(0, target.height / 2f, 0));
            default -> null;
        };

        if (smartAim.isToggled() && needRot != null) {
            RayTrace hit = RayCastUtils.rayCast(needRot, distance.getValue(), 0);
            RayTrace hits = RayCastUtils.rayCast(distance.getValue(), 0, needRot);

            if (hit.typeOfHit == RayTrace.RayType.BLOCK && hits.typeOfHit == RayTrace.RayType.ENTITY) {
                needRot = RotUtils.getPossibleBestRotation(needRot, box);
            }
        }

        return needRot;
    }
}
