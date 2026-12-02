import net.minecraft.client.main.Main;

void main(String[] args) {
    File file = new File(System.getProperty("user.home") + File.separator + "AppData" + File.separator + "Roaming" + File.separator + ".minecraft");
    File file2 = new File(file + File.separator + "assets");
    Main.main(
        concat(new String[]{
            "--version", "AutoTool",
            "--accessToken", "0",
            "--assetsDir", file2.toString(),
            "--gameDir", file.toString(),
            "--assetIndex", "1.8",
            "--userProperties", "{}"
        }, args));
}

public static <T> T[] concat(T[] first, T[] second) {
    T[] result = Arrays.copyOf(first, first.length + second.length);
    System.arraycopy(second, 0, result, first.length, second.length);
    return result;
}
