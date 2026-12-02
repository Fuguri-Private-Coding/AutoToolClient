package fuguriprivatecoding.autotoolrecode.handle;

import fuguriprivatecoding.autotoolrecode.event.Event;
import fuguriprivatecoding.autotoolrecode.event.EventListener;
import fuguriprivatecoding.autotoolrecode.event.events.player.ClickEvent;
import fuguriprivatecoding.autotoolrecode.event.events.player.LegitClickTimingEvent;
import fuguriprivatecoding.autotoolrecode.event.events.world.TickEvent;
import fuguriprivatecoding.autotoolrecode.module.Modules;
import fuguriprivatecoding.autotoolrecode.module.impl.combat.ClickSettings;
import fuguriprivatecoding.autotoolrecode.module.impl.combat.TimerRange;
import fuguriprivatecoding.autotoolrecode.module.impl.connect.BackTrack;
import fuguriprivatecoding.autotoolrecode.utils.Utils;
import fuguriprivatecoding.autotoolrecode.utils.interfaces.Imports;
import fuguriprivatecoding.autotoolrecode.utils.target.TargetStorage;
import lombok.Getter;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.RayTrace;

public class Clicks implements Imports, EventListener {

    @Getter
    private static final Clicks instance = new Clicks();
    private Clicks() {}

    public void init() {
        registerToEvents();
    }

    private final ClickSettings clickSettings = Modules.getInstance().getModule(ClickSettings.class);

    @Getter int clicks;

    int start;
    int end;

    boolean canceled = false;

    @Override
    public void onEvent(Event event) {
        EntityLivingBase target = TargetStorage.getTargetOrSelectedEntity();

        if (event instanceof LegitClickTimingEvent) {
            boolean clicking = needClick(target, canceled);

            int iters = clicks;
            clicks = 0;

            if (clicking) {
                for (int i = 0; i < iters; i++) {
                    mc.clickMouse();
                }
            }
        }

        if (event instanceof TickEvent e) {
            if (target != null && target.hurtTime == 10 && target.isEntityAlive()) {
                start = clickSettings.startHurtTime.getRandomizedIntValue();
                end = clickSettings.endHurtTime.getRandomizedIntValue();
            }
            canceled = e.isCanceled();
        }

        if (event instanceof ClickEvent e && e.getButton() == ClickEvent.Button.LEFT) {
            if (target instanceof EntityPlayer player && isFriend(player)) {
                e.cancel();
            }
        }
    }

    @Override
    public boolean shouldListenEvents() {
        return Utils.nullCheck();
    }

    public boolean needClick(EntityLivingBase target, boolean tickCanceled) {
        if (mc.rayTrace.typeOfHit == RayTrace.RayType.BLOCK) return false;
        if (target != null && BackTrack.needCancel(target)) return false;
        if (tickCanceled) return false;

        if (TimerRange.isWorking())
            return false;

        if (target == null || !clickSettings.isToggled()) {
            return true;
        }

        if (target instanceof EntityPlayer player && isFriend(player)) {
            return false;
        }

        return target.hurtTime <= start || mc.thePlayer.hurtTime >= end;
    }

    public void addClick() {
        if (canceled) return;
        clicks++;
    }

    private boolean isFriend(EntityPlayer player) {
        return !player.isValid() && clickSettings.noFriendDamage.isToggled();
    }
}
