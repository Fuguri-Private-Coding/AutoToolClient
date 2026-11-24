package fuguriprivatecoding.autotoolrecode.module.impl.visual.dynamicisland.impl;

import fuguriprivatecoding.autotoolrecode.module.impl.visual.dynamicisland.IslandComponent;
import fuguriprivatecoding.autotoolrecode.module.impl.visual.dynamicisland.IslandContext;
import fuguriprivatecoding.autotoolrecode.utils.render.color.Colors;
import fuguriprivatecoding.autotoolrecode.utils.render.shader.impl.TextureUtils;
import net.minecraft.util.ResourceLocation;
import smtc.TrackInfo;

import java.awt.Color;

public class MediaIsland extends IslandComponent {

    public static IslandComponent create(IslandContext ctx) {
        return ctx.player() && ctx.currentScreen() != null ? new MediaIsland() : null;
    }

    @Override
    public String getKey(IslandContext ctx) {
        TrackInfo trackInfo = ctx.mediaController().getCurrent();
        return "media:" + trackInfo.title() + "|" + trackInfo.artist();
    }

    @Override
    public float getWidth(IslandContext ctx) {
        TrackInfo trackInfo = ctx.mediaController().getCurrent();

        float img = ctx.imageSize().getValue();
        float rectWidthWithImage = img + 45;

        float titleWidth = Math.max(ctx.regular().width(trackInfo.title(), 8), rectWidthWithImage);
        float artistWidth = Math.max(ctx.regular().width(trackInfo.artist(), 6), rectWidthWithImage);

        return Math.max(titleWidth, artistWidth) + img + 5;
    }

    @Override
    public float getHeight() {
        return 25;
    }

    @Override
    public void draw(IslandContext ctx) {
        TrackInfo trackInfo = ctx.mediaController().getCurrent();

        ResourceLocation songImage = ctx.mediaController().getSongLocation();

        float img = ctx.imageSize().getValue();
        float alpha = ctx.textAlpha().getValue();

        if (songImage != null) {
            TextureUtils.texture(songImage, 0, 0, img, img, 5, 1f, Colors.WHITE.withAlpha(alpha));
        }

        float textX = img + 5;
        float textY = 7;

        float heightTitle = ctx.regular().height(trackInfo.title(), 8);
        Color textColor = ctx.whiteColor().withAlpha(alpha);

        ctx.regular().draw(trackInfo.title(), textX, textY, 8, textColor);
        ctx.regular().draw(trackInfo.artist(), textX, textY + heightTitle + 3, 6, textColor);
    }
}
