package fuguriprivatecoding.autotoolrecode.event.events.player;

import fuguriprivatecoding.autotoolrecode.event.Event;
import lombok.Getter;

public class SwitchSlotEvent extends Event {
    @Getter
    private static final SwitchSlotEvent instance = new SwitchSlotEvent();
    private SwitchSlotEvent() {}
}
