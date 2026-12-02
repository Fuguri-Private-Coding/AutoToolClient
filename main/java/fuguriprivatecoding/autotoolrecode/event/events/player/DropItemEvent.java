package fuguriprivatecoding.autotoolrecode.event.events.player;

import fuguriprivatecoding.autotoolrecode.event.Event;
import lombok.Getter;

public class DropItemEvent extends Event {
    @Getter
    private static final DropItemEvent instance = new DropItemEvent();
    private DropItemEvent() {}
}
