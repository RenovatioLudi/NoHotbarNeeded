package gtnhqol.nohotbarneeded.smoketest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import java.lang.reflect.Method;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//#if >=26.1.2
import net.minecraft.client.input.KeyEvent;
//#else
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
//#endif
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Version-specific Minecraft calls for {@link NoHotbarNeededSmoke}. */
final class SmokeVersion {

    private static final int RELEASE = 0, PRESS = 1;

    private SmokeVersion() {
    }

    static Screen screen(Minecraft mc) {
        //#if <=26.1.2
        return mc.screen;
        //#else
        return mc.gui.screen();
        //#endif
    }

    static void setScreen(Minecraft mc, Screen screen) {
        //#if <=26.1.2
        mc.setScreen(screen);
        //#else
        mc.gui.setScreen(screen);
        //#endif
    }

    static boolean menuUp(Minecraft mc) {
        //#if <=1.21.1
        return mc.getOverlay() == null && mc.level == null && mc.screen != null;
        //#else
        return mc.isGameLoadFinished() && mc.level == null && screen(mc) != null;
        //#endif
    }

    static void resizeGui(Minecraft mc) {
        //#if <=1.21.1
        mc.resizeDisplay();
        //#else
        mc.resizeGui();
        //#endif
    }

    static long handle(Window w) {
        //#if <=1.21.1
        return w.getWindow();
        //#else
        return w.handle();
        //#endif
    }

    static double[] slotCenter(AbstractContainerScreen<?> screen, Slot slot,
            Function<AbstractContainerScreen<?>, int[]> origin) {
        //#if >=26.4
        for (var child : screen.children()) {
            if (child instanceof net.minecraft.client.gui.components.inventory.SlotWidget w && w.slot() == slot) {
                return new double[] {w.getX() + w.getWidth() / 2.0, w.getY() + w.getHeight() / 2.0};
            }
        }
        //#endif
        int[] o = origin.apply(screen);
        return new double[] {o[0] + slot.x + 8.0, o[1] + slot.y + 8.0};
    }

    static void openWorld(Minecraft mc, String name) {
        if (mc.getLevelSource().levelExists(name)) {
            //#if 1.20.1
            mc.createWorldOpenFlows().loadLevel(new TitleScreen(), name);
            //#else
            mc.createWorldOpenFlows().openWorld(name, () -> setScreen(mc, new TitleScreen()));
            //#endif
            return;
        }
        //#if <=1.21.1
        LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(),
                WorldDataConfiguration.DEFAULT);
        //#else
        LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT, true,
                WorldDataConfiguration.DEFAULT);
        //#endif
        mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(12345L, false, false),
                //#if 1.20.1
                WorldPresets::createNormalWorldDimensions);
                //#else
                WorldPresets::createNormalWorldDimensions, new TitleScreen());
                //#endif
    }

    static int keyCode(String name) {
        String n = name.equalsIgnoreCase("esc") ? "escape" : name.toLowerCase(java.util.Locale.ROOT);
        return InputConstants.getKey("key.keyboard." + n).getValue();
    }

    static void move(Minecraft mc, double rx, double ry) throws ReflectiveOperationException {
        Window w = mc.getWindow();
        //#if <=1.21.1
        method(mc.mouseHandler.getClass(), new String[] {"onMove", "m_91561_", "method_1600"}, long.class, double.class,
                double.class).invoke(mc.mouseHandler, handle(w), rx, ry);
        //#elif <=26.2
        method(mc.mouseHandler.getClass(), new String[] {"onMove"}, long.class, double.class, double.class)
                .invoke(mc.mouseHandler, handle(w), rx, ry);
        //#else
        method(mc.mouseHandler.getClass(), new String[] {"onMove"}, long.class, double.class, double.class, double.class,
                double.class).invoke(mc.mouseHandler, handle(w), rx, ry, 0.0, 0.0);
        //#endif
    }

    static void pressKey(Minecraft mc, int key) throws ReflectiveOperationException {
        Window w = mc.getWindow();
        //#if <=1.21.1
        Method keyPress = method(mc.keyboardHandler.getClass(), new String[] {"keyPress", "m_90893_", "method_1466"}, long.class,
                int.class, int.class, int.class, int.class);
        int scan = org.lwjgl.glfw.GLFW.glfwGetKeyScancode(key);
        keyPress.invoke(mc.keyboardHandler, handle(w), key, scan, PRESS, 0);
        keyPress.invoke(mc.keyboardHandler, handle(w), key, scan, RELEASE, 0);
        //#else
        Method keyPress = method(mc.keyboardHandler.getClass(), new String[] {"keyPress"}, long.class, int.class, KeyEvent.class);
        KeyEvent ev = keyEvent(key);
        keyPress.invoke(mc.keyboardHandler, handle(w), PRESS, ev);
        keyPress.invoke(mc.keyboardHandler, handle(w), RELEASE, ev);
        //#endif
    }

    //#if <=1.21.1
    //#elif <=26.2
    private static KeyEvent keyEvent(int key) {
        return new KeyEvent(key, org.lwjgl.glfw.GLFW.glfwGetKeyScancode(key), 0);
    }
    //#elif 26.3
    private static KeyEvent keyEvent(int key) {
        return new KeyEvent(key, key, 0);
    }
    //#else
    private static KeyEvent keyEvent(int key) {
        return new KeyEvent(key, key, 0, false);
    }
    //#endif

    private static Method method(Class<?> owner, String[] names, Class<?>... params) throws NoSuchMethodException {
        for (Class<?> c = owner; c != null; c = c.getSuperclass()) {
            for (String n : names) {
                try {
                    Method m = c.getDeclaredMethod(n, params);
                    m.setAccessible(true);
                    return m;
                } catch (NoSuchMethodException ignored) {
                }
            }
        }
        throw new NoSuchMethodException(owner.getName() + "." + names[0]);
    }

    static void screenshot(Minecraft mc, Consumer<NativeImage> then) {
        //#if <=1.21.1
        then.accept(Screenshot.takeScreenshot(mc.getMainRenderTarget()));
        //#elif 26.1.2
        Screenshot.takeScreenshot(mc.getMainRenderTarget(), then);
        //#else
        Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), then);
        //#endif
    }
}
