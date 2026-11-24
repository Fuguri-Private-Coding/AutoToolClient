package fuguriprivatecoding.autotoolrecode.module.impl.visual.dynamicisland;

import fuguriprivatecoding.autotoolrecode.utils.animation.EasingAnimation;
import fuguriprivatecoding.autotoolrecode.utils.render.color.Colors;
import fuguriprivatecoding.autotoolrecode.utils.render.shader.impl.msdf.MsdfFont;
import fuguriprivatecoding.autotoolrecode.utils.sound.music.MediaController;
import net.minecraft.client.gui.GuiScreen;

public record IslandContext(MsdfFont bold, MsdfFont regular, Colors whiteColor, MediaController mediaController,
                            EasingAnimation imageSize, EasingAnimation textAlpha, boolean player,
                            GuiScreen currentScreen) {
}
