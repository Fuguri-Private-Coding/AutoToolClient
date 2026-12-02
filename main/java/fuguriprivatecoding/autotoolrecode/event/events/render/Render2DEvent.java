package fuguriprivatecoding.autotoolrecode.event.events.render;

import fuguriprivatecoding.autotoolrecode.event.Event;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;

public class Render2DEvent extends Event {
    @Getter
    private static final Render2DEvent instance = new Render2DEvent();
    private Render2DEvent() {}
    @Getter @Setter
    ScaledResolution scaledResolution;
    @Getter @Setter
    GuiScreen currentScreen;
    @Getter @Setter
    int mouseX, mouseY;
}
