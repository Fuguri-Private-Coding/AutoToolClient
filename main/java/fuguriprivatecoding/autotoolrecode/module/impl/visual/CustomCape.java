package fuguriprivatecoding.autotoolrecode.module.impl.visual;

import fuguriprivatecoding.autotoolrecode.Client;
import fuguriprivatecoding.autotoolrecode.event.Event;
import fuguriprivatecoding.autotoolrecode.event.events.world.WorldChangeEvent;
import fuguriprivatecoding.autotoolrecode.module.Category;
import fuguriprivatecoding.autotoolrecode.module.Module;
import fuguriprivatecoding.autotoolrecode.module.ModuleInfo;
import fuguriprivatecoding.autotoolrecode.setting.impl.Mode;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

@ModuleInfo(name = "CustomCape", category = Category.VISUAL, description = "Изменяет вам плащ.")
public class CustomCape extends Module {

    public Mode capeMode = new Mode("CapeMode", this)
        .addMode("None")
        .setMode("None")
        ;

    DynamicTexture dynamicTexture;
    BufferedImage capeImage;
    public String selectedCape = "none";
    File capeFile;

    public CustomCape() {
        updateCape();
    }

    @Override
    public void onToggle(boolean toggled) {
        if (toggled) {
            selectedCape = "";
            updateCape();
        }
    }

    @Override
    public void onEvent(Event event) {
        if (event instanceof WorldChangeEvent) selectedCape = "";
    }

    public void updateCape() {
        capeMode.getModes().clear();
        capeMode.addMode("None");
        for (File cape : Objects.requireNonNull(Client.getInstance().CAPE_DIRECTORY.listFiles())) {
            capeMode.addMode(cape.getName().replaceAll(".png", ""));
        }
    }

    public ResourceLocation getCape() {
        if (!selectedCape.equalsIgnoreCase(capeMode.getMode())) {
            capeFile = new File(Client.getInstance().CAPE_DIRECTORY, capeMode.getMode() + ".png");
            if (!capeFile.exists()) return null;

            try (InputStream inputStream = new FileInputStream(capeFile)) {
                capeImage = ImageIO.read(inputStream);

                if (capeImage == null) {
                    System.err.println("Failed to load cape: " + capeMode.getMode());
                    return null;
                }

                dynamicTexture = new DynamicTexture(capeImage);
                return mc.getTextureManager().getDynamicTextureLocation(
                    "custom_cape_" + capeMode.getMode().toLowerCase(),
                    dynamicTexture
                );
            } catch (IOException e) {
                System.out.println(e.getMessage());
                return null;
            } finally {
                selectedCape = capeMode.getMode();
            }
        }
        return null;
    }
}