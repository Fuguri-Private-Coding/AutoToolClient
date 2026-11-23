package fuguriprivatecoding.autotoolrecode.module.impl.visual;

import fuguriprivatecoding.autotoolrecode.event.Event;
import fuguriprivatecoding.autotoolrecode.event.events.render.RenderScreenEvent;
import fuguriprivatecoding.autotoolrecode.module.Category;
import fuguriprivatecoding.autotoolrecode.module.Module;
import fuguriprivatecoding.autotoolrecode.module.ModuleInfo;
import fuguriprivatecoding.autotoolrecode.module.impl.visual.dynamicisland.IslandComponent;
import fuguriprivatecoding.autotoolrecode.module.impl.visual.dynamicisland.IslandContext;
import fuguriprivatecoding.autotoolrecode.module.impl.visual.dynamicisland.impl.DefaultIsland;
import fuguriprivatecoding.autotoolrecode.module.impl.visual.dynamicisland.impl.DescriptionIsland;
import fuguriprivatecoding.autotoolrecode.module.impl.visual.dynamicisland.impl.MediaIsland;
import fuguriprivatecoding.autotoolrecode.module.impl.visual.dynamicisland.impl.NotificationIsland;
import fuguriprivatecoding.autotoolrecode.setting.impl.CheckBox;
import fuguriprivatecoding.autotoolrecode.setting.impl.ColorSetting;
import fuguriprivatecoding.autotoolrecode.utils.animation.Easing;
import fuguriprivatecoding.autotoolrecode.utils.animation.EasingAnimation;
import fuguriprivatecoding.autotoolrecode.utils.gui.GuiUtils;
import fuguriprivatecoding.autotoolrecode.utils.gui.ScaleUtils;
import fuguriprivatecoding.autotoolrecode.utils.render.RenderUtils;
import fuguriprivatecoding.autotoolrecode.utils.render.color.ColorUtils;
import fuguriprivatecoding.autotoolrecode.utils.render.color.Colors;
import fuguriprivatecoding.autotoolrecode.utils.render.shader.impl.BloomUtils;
import fuguriprivatecoding.autotoolrecode.utils.render.shader.impl.BlurUtils;
import fuguriprivatecoding.autotoolrecode.utils.render.shader.impl.FresnelUtils;
import fuguriprivatecoding.autotoolrecode.utils.render.shader.impl.RoundedUtils;
import fuguriprivatecoding.autotoolrecode.utils.render.shader.impl.msdf.Fonts;
import fuguriprivatecoding.autotoolrecode.utils.render.shader.impl.msdf.MsdfFont;
import fuguriprivatecoding.autotoolrecode.utils.render.stencil.StencilUtils;
import fuguriprivatecoding.autotoolrecode.utils.sound.music.MediaController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import smtc.TrackInfo;

import java.awt.*;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

@ModuleInfo(name = "DynamicIsland", category = Category.VISUAL)
public class DynamicIsland extends Module {
    private final CheckBox blur = new CheckBox("Blur", this, false);
    private final CheckBox glass = new CheckBox("Glass", this, false);

    private final ColorSetting color = new ColorSetting("Color", this);

    private static final DateFormat FORMAT = new SimpleDateFormat("HH:mm");

    private final EasingAnimation width, height, textAlpha, rectRadius, imageSize, buttonAlpha;

    private Runnable currentRun;

    private String displayedKey;

    private float additionalHeight = 0;
    private float additionalWidth = 0;

    EasingAnimation textFadeAnimation = new EasingAnimation();
    EasingAnimation textCtxAnim = new EasingAnimation();

    private final Date date = new Date();

    private boolean opened, pressed = false, media = false;

    public DynamicIsland() {
        width = new EasingAnimation();
        height = new EasingAnimation();
        textAlpha = new EasingAnimation();
        imageSize = new EasingAnimation();
        buttonAlpha = new EasingAnimation();
        rectRadius = new EasingAnimation();
    }

    @Override
    public void onEvent(Event event) {
        if (!(event instanceof RenderScreenEvent)) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        MsdfFont boldFont = Fonts.get("Bold");
        MsdfFont regularFont = Fonts.get("Regular");
        ScaledResolution sc = ScaleUtils.getScaledResolution();

        rectRadius.setEnd(opened ? 10f : 7.5f);

        float rectX = sc.getScaledWidth() / 2f - this.width.getValue() / 2f + 5;
        float rectY = 5 + 5;

        Color rectColor = color.getFadedColor();

        float brightness = (rectColor.getRed() * 0.299f + rectColor.getGreen() * 0.587f + rectColor.getBlue() * 0.114f) / 255f;

        textCtxAnim.setEnd(brightness > 0.7f);
        textCtxAnim.update(2, Easing.OUT_CUBIC);

        Colors whiteColor = new Colors(ColorUtils.interpolateColor(Colors.WHITE, Colors.BLACK, textCtxAnim.getValue()));

        MediaController mediaController = MediaController.getInstance();

        TrackInfo info = mediaController.getCurrent();

        boolean playing = info.isPlaying();

        boolean hoveredRect = GuiUtils.isMouseHovered(rectX - 5, rectY - 5, additionalWidth + 10, additionalHeight + 15);

        if (hoveredRect && Mouse.isButtonDown(0) && !pressed) {
            media = !media;
        }

        if (hoveredRect) {
            pressed = Mouse.isButtonDown(0);
        }

        IslandContext ctx = new IslandContext(boldFont, regularFont, whiteColor, mediaController, info, imageSize, textAlpha, media, mc.currentScreen);

        IslandComponent component = MediaIsland.create(ctx);
        if (component == null) component = NotificationIsland.create(ctx);
        if (component == null) component = DescriptionIsland.create(ctx);
        if (component == null) component = DefaultIsland.create(ctx);

        IslandComponent finalComponent = component;
        updateRun(() -> finalComponent.draw(ctx), component.getKey(ctx), component.getWidth(ctx), component.getHeight());

        if (mc.currentScreen != null && buttonAlpha.getValue() > 0.01f) {
            float widthRect = 50;

            String playText = playing ? "||" : "|>";
            float playTextWidth = boldFont.width(playText, 8);

            float buttonsY = rectY + height.getValue() + 5;

            float renderX = rectX + ((width.getValue() - 10) / 2f) - widthRect / 2f;

            float prevX = renderX + 5;
            float playX = renderX + widthRect / 2f - playTextWidth / 2f;
            float nextX = renderX + widthRect - 10;

            boolean isHoveredPrev = GuiUtils.isMouseHovered(prevX, buttonsY, 10, 10);
            boolean isHoveredPlay = GuiUtils.isMouseHovered(playX, buttonsY, 10, 10);
            boolean isHoveredNext = GuiUtils.isMouseHovered(nextX, buttonsY, 10, 10);

            float ba = buttonAlpha.getValue();
            Color color = whiteColor.withAlpha(ba);

            Color nextColor = isHoveredNext ? color.darker() : color;
            Color playColor = isHoveredPlay ? color.darker() : color;
            Color prevColor = isHoveredPrev ? color.darker() : color;

            if (glass.isToggled()) {
                FresnelUtils.drawScreen(renderX, rectY + height.getValue(), widthRect, 15, 7.5f,2f, 10f, Colors.WHITE.withAlpha(0f), 1f,
                        2f, true, 1f, 0.1f, Colors.WHITE.withAlpha(ba)
                );
            }

            RoundedUtils.drawRect(renderX, rectY + height.getValue(), widthRect, 15, 7.5f, new Colors(this.color.getFadedColor()).withMultiplyAlphaClamp(ba));
            regularFont.draw("<", prevX, buttonsY + 1, 12, prevColor);
            boldFont.draw(playText, playX, buttonsY - 1, 8, playColor);
            regularFont.draw(">", nextX, buttonsY + 1, 12, nextColor);

            if (blur.isToggled()) {
                BlurUtils.startWrite();
                RoundedUtils.drawRect(renderX, rectY + height.getValue(), widthRect, 15, 7.5f, Colors.WHITE.withAlpha(ba));
                BlurUtils.stopWrite();
            }

            BloomUtils.startWrite();
            RenderUtils.drawMixedRoundedRect(renderX, rectY + height.getValue(), widthRect, 15, 7.5f, new Colors(this.color.getFadedColor()).withMultiplyAlphaClamp(ba), new Colors(this.color.getFadedColor()).withMultiplyAlphaClamp(ba), 3f);
            BloomUtils.stopWrite();

            if (media && this.width.getValue() == 10 + this.additionalWidth) {
                boolean clicked = Mouse.isButtonDown(0) && !pressed;

                if (clicked && isHoveredPrev) mediaController.prev();
                if (clicked && isHoveredPlay) mediaController.playPause();
                if (clicked && isHoveredNext) mediaController.next();

                pressed = Mouse.isButtonDown(0);
            }
        }

        width.setEnd(10 + additionalWidth);
        height.setEnd(15 + additionalHeight);
        imageSize.setEnd(mc.currentScreen != null && media ? 30f : 10f);
        buttonAlpha.setEnd(media && mc.currentScreen != null);

        opened = additionalHeight > 0;

        width.update(5, Easing.OUT_CUBIC);
        height.update(5, Easing.OUT_CUBIC);
        textAlpha.update(5, Easing.OUT_CUBIC);
        rectRadius.update(4, Easing.IN_OUT_CUBIC);
        imageSize.update(4, Easing.OUT_BACK);
        buttonAlpha.update(5, Easing.OUT_CUBIC);

        float x = sc.getScaledWidth() / 2f - width.getValue() / 2f;
        float y = 5;
        float width = this.width.getValue();
        float height = this.height.getValue();

        date.setTime(System.currentTimeMillis());

        String currentTimeText = FORMAT.format(date);

        float timeWidth = boldFont.width(currentTimeText, 8);

        float timeX = x - timeWidth - 3;
        float timeY = y + 5;

        if (glass.isToggled()) {
            FresnelUtils.drawScreen(x, y, width, height, rectRadius.getValue(), 2f, 10f, Colors.WHITE.withAlpha(0f), 1f,
                    2f, true, 10f, 0.05f, Colors.WHITE.withAlpha(1f)
            );
        }

        RoundedUtils.drawRect(x, y, width, height, rectRadius.getValue(), this.color.getFadedColor());

        if (blur.isToggled()) {
            BlurUtils.startWrite();
            RoundedUtils.drawRect(x, y, width, height, rectRadius.getValue(), Colors.WHITE);
            BlurUtils.stopWrite();
        }

        BloomUtils.startWrite();
        RenderUtils.drawMixedRoundedRect(x, y, width, height, rectRadius.getValue(), this.color.getFadedColor(), this.color.getFadedColor(), 3f);
        BloomUtils.stopWrite();

        float translateX = x + 5;
        float translateY = y + 5;

        GL11.glPushMatrix();
        StencilUtils.setUpTexture(x, y, width, height, rectRadius.getValue());
        StencilUtils.writeTexture();
        GL11.glTranslated(translateX, translateY, 0);
        currentRun.run();
        StencilUtils.endWriteTexture();
        GL11.glPopMatrix();

        Color backColor = RenderUtils.getPixelColor(ScaleUtils.getScaledResolution(), timeX, timeY);
        float backBrightness = (backColor.getRed() * 0.299f + backColor.getGreen() * 0.587f + backColor.getBlue() * 0.114f) / 255f;

        textFadeAnimation.setEnd(backBrightness > 0.7f);
        textFadeAnimation.update(2f, Easing.OUT_CUBIC);

        Color elementColor = new Colors(ColorUtils.interpolateColor(Colors.WHITE, Colors.BLACK, textFadeAnimation.getValue())).withAlphaClamp(1 - buttonAlpha.getValue());

        boldFont.draw(currentTimeText, timeX - 2, timeY, 8, elementColor);

        float internetX = x + width + 5;
        float internetY = y + 5;

        RenderUtils.drawRect(internetX, internetY + 2, 1f, 2, elementColor);
        RenderUtils.drawRect(internetX + 2f, internetY + 1, 1f, 3, elementColor);
        RenderUtils.drawRect(internetX + 2f + 2f, internetY, 1f, 4, elementColor);
    }

    @Override
    public boolean shouldListenEvents() {
        return isToggled();
    }

    private void updateRun(Runnable run, String key, float additionalWidth, float additionalHeight) {
        this.additionalWidth = additionalWidth;
        this.additionalHeight = additionalHeight;

        if (displayedKey == null || !displayedKey.equals(key)) {
            if (textAlpha.getValue() <= 0.05f) {
                currentRun = run;
                displayedKey = key;
                textAlpha.setEnd(1f);
            } else {
                textAlpha.setEnd(0f);
            }
        } else {
            currentRun = run;
            textAlpha.setEnd(1f);
        }
    }
}
