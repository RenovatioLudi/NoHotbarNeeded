package gtnhqol.nohotbarneeded.smoketest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import gtnhqol.nohotbarneeded.NoHotbarNeeded;
import gtnhqol.nohotbarneeded.NoHotbarNeededConfig;
import gtnhqol.nohotbarneeded.NoHotbarNeededServer;
import gtnhqol.nohotbarneeded.api.NoHotbarNeededApi;
import gtnhqol.nohotbarneeded.client.NoHotbarNeededClient;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * In-game smoke test driver for NoHotbarNeeded. Built into its own dev-only jar via {@code tools/build.sh <mc> --driver}
 * and never shipped in the mod jar.
 */
public final class NoHotbarNeededSmoke {

    private static final Logger LOG = LoggerFactory.getLogger("NHN-SMOKE");
    private static final String WORLD = "nhntest";

    /** Supplies container screen {@code (leftPos, topPos)} on {@code <= 26.3}; set by each loader entrypoint. */
    public static Function<AbstractContainerScreen<?>, int[]> screenOrigin = s -> new int[] {0, 0};

    private final Deque<String> queue = new ArrayDeque<>();
    private final Path dir = Path.of("nohotbarneeded-smoketest").toAbsolutePath();
    private final Path out = dir.resolve("out.log");
    private int waitTicks, menuTicks, errors, passes, fails;
    private boolean started, waitingForWorld, wrapped;
    private String section = "";
    private double lastX = -1, lastY = -1;
    private final List<String> sent = new CopyOnWriteArrayList<>();
    private final AtomicInteger apiCallbackCalls = new AtomicInteger();
    private final AtomicInteger apiCallbackLastSlot = new AtomicInteger(-1);

    public NoHotbarNeededSmoke() {
        try {
            Files.createDirectories(dir.resolve("shots"));
            Files.writeString(out, "");
            Path script = dir.resolve("script.txt");
            if (Files.exists(script)) queue.addAll(Files.readAllLines(script));
        } catch (IOException e) {
            throw new RuntimeException("NoHotbarNeeded smoke test: cannot set up " + dir, e);
        }
        report("driver loaded");
    }

    private static Screen screen(Minecraft mc) {
        return SmokeVersion.screen(mc);
    }

    /** Call at the end of every client tick. */
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (!SmokeVersion.menuUp(mc)) {
                menuTicks = 0;
                return;
            }
            if (++menuTicks < 40) return;
            started = true;
            report("READY title screen");
        }
        if (waitingForWorld) {
            if (mc.player == null || mc.level == null || screen(mc) != null) return;
            waitingForWorld = false;
            waitTicks = 60;
            report("IN_WORLD " + WORLD);
            return;
        }
        if (waitTicks > 0) {
            waitTicks--;
            return;
        }
        while (!queue.isEmpty()) {
            String line = queue.poll().strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            try {
                run(mc, line);
            } catch (Throwable t) {
                errors++;
                StringWriter sw = new StringWriter();
                t.printStackTrace(new PrintWriter(sw));
                report("ERROR in '" + line + "': " + sw);
            }
            break;
        }
    }

    private void run(Minecraft mc, String line) throws Exception {
        String[] a = line.split("\\s+");
        Window w = mc.getWindow();
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "section" -> {
                section = line.substring(8).strip();
                report("== " + section);
            }
            case "world" -> {
                wrapPackets();
                SmokeVersion.openWorld(mc, WORLD);
                waitingForWorld = true;
                report("opening world " + WORLD);
            }
            case "wait" -> waitTicks = Integer.parseInt(a[1]);
            case "cmd" -> {
                String c = line.substring(line.indexOf(' ') + 1);
                mc.player.connection.sendCommand(c.startsWith("/") ? c.substring(1) : c);
                waitTicks = 5;
            }
            case "inv" -> {
                SmokeVersion.setScreen(mc, new InventoryScreen(mc.player));
                waitTicks = 15;
                report("opened inventory");
            }
            case "close" -> {
                if (screen(mc) != null) screen(mc).onClose();
                waitTicks = 5;
            }
            case "useblock" -> {
                BlockPos p = mc.player.blockPosition().offset(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]));
                var result = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false));
                waitTicks = 20;
                report("used block " + p.toShortString() + ": " + result);
            }
            case "guiscale" -> {
                mc.options.guiScale().set(Integer.parseInt(a[1]));
                SmokeVersion.resizeGui(mc);
                waitTicks = 20;
                report("gui scale " + w.getGuiScale() + " (" + w.getGuiScaledWidth() + "x" + w.getGuiScaledHeight() + ")");
            }
            case "set" -> {
                Field f = NoHotbarNeededConfig.class.getField(a[1]);
                if (f.getType() == boolean.class) f.setBoolean(null, Boolean.parseBoolean(a[2]));
                else if (f.getType() == int.class) f.setInt(null, Integer.parseInt(a[2]));
                report("config " + a[1] + "=" + a[2]);
            }
            case "registerapi" -> {
                apiCallbackCalls.set(0);
                apiCallbackLastSlot.set(-1);
                NoHotbarNeededApi.register(Items.DIRT, (player, slotIdx) -> {
                    apiCallbackCalls.incrementAndGet();
                    apiCallbackLastSlot.set(slotIdx);
                });
                report("registered test API handler on minecraft:dirt");
            }
            case "unregisterapi" -> {
                NoHotbarNeededApi.unregister(Items.DIRT);
                report("unregistered test API handler on minecraft:dirt");
            }
            case "hoverslot" -> hoverPlayerSlot(mc, Integer.parseInt(a[1]));
            case "hovercontainer" -> hoverContainerSlot(mc, Integer.parseInt(a[1]));
            case "hovermenu" -> hoverMenuSlot(mc, Integer.parseInt(a[1]));
            case "menuuse" -> {
                int slot = Integer.parseInt(a[1]);
                var server = mc.getSingleplayerServer();
                var id = mc.player.getUUID();
                server.execute(() -> {
                    var p = server.getPlayerList().getPlayer(id);
                    NoHotbarNeededServer.useFromSlot(p, slot, held -> p.openMenu(new SimpleMenuProvider(
                            (menuId, inv, player) -> ChestMenu.threeRows(menuId, inv), Component.literal("nhn test"))));
                });
                waitTicks = 15;
                report("item menu opened from slot " + slot);
            }
            case "recipebook" -> {
                // toggle: shows or hides the recipe book; search: puts the cursor in its search box
                RecipeBookComponent book = (RecipeBookComponent) fieldOfType(screen(mc), RecipeBookComponent.class);
                if (a[1].equals("toggle")) book.toggleVisibility();
                else ((EditBox) fieldOfType(book, EditBox.class)).setFocused(true);
                waitTicks = 10;
                report("recipe book " + a[1] + ", visible=" + book.isVisible());
            }
            case "kick" -> {
                var server = mc.getSingleplayerServer();
                var id = mc.player.getUUID();
                server.execute(() -> server.getPlayerList().getPlayer(id).connection
                        .disconnect(Component.literal("nhn test")));
                waitTicks = 100;
                report("kicked the player");
            }
            case "die" -> {
                // dies on the server and reads the two slots at once: after 20 ticks the body is removed, which closes
                // the menu and would put the stacks back on its own
                var server = mc.getSingleplayerServer();
                var id = mc.player.getUUID();
                int first = Integer.parseInt(a[1]);
                int second = Integer.parseInt(a[2]);
                server.execute(() -> {
                    var p = server.getPlayerList().getPlayer(id);
                    p.setHealth(0);
                    p.die(p.damageSources().genericKill());
                    atDeath = itemId(p.getInventory().getItem(first)) + "," + itemId(p.getInventory().getItem(second));
                });
                waitTicks = 40;
                report("died with slots " + first + " and " + second + " watched");
            }
            case "respawn" -> {
                mc.player.respawn();
                waitTicks = 40;
                report("respawned");
            }
            case "resetkeys" -> {
                KeyMapping.resetMapping();
                KeyMapping.click(InputConstants.getKey(NoHotbarNeededClient.activateKey.saveString()));
                waitTicks = 2;
                report("rebuilt the key table and clicked G with no screen open");
            }
            case "key" -> {
                if (lastX >= 0) moveMouse(mc, lastX, lastY);
                SmokeVersion.pressKey(mc, SmokeVersion.keyCode(a[1]));
                waitTicks = 6;
                report("pressed " + a[1]);
            }
            case "shot" -> {
                if (lastX >= 0) moveMouse(mc, lastX, lastY);
                shot(mc, a[1]);
                waitTicks = 10;
            }
            case "clear" -> {
                sent.clear();
                report("cleared packet log");
            }
            case "expect" -> {
                String got = probe(mc, a);
                String expected = a[a.length - 1];
                String label = line.substring(7, line.lastIndexOf(' ')).strip();
                check(label + " == " + expected, got.equals(expected), got);
            }
            case "expectmin" -> {
                String got = probe(mc, a);
                int want = Integer.parseInt(a[a.length - 1]);
                String label = line.substring(10, line.lastIndexOf(' ')).strip();
                check(label + " >= " + want, Integer.parseInt(got) >= want, got);
            }
            case "print" -> report("PROBE " + line.substring(6) + " = " + probe(mc, new String[] {"print", a[1], a.length > 2 ? a[2] : "", ""}));
            case "quit" -> {
                report("QUIT errors=" + errors + " passes=" + passes + " fails=" + fails);
                mc.stop();
            }
            default -> {
                errors++;
                report("ERROR unknown command '" + line + "'");
            }
        }
    }

    private static Object fieldOfType(Object owner, Class<?> type) throws ReflectiveOperationException {
        for (Class<?> c = owner.getClass(); c != Object.class; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(field.getModifiers()) || !type.isAssignableFrom(field.getType())) continue;
                field.setAccessible(true);
                return field.get(owner);
            }
        }
        throw new NoSuchFieldException(type.getSimpleName() + " in " + owner.getClass());
    }

    private volatile String atDeath = "";

    private void hoverPlayerSlot(Minecraft mc, int invSlotIdx) throws ReflectiveOperationException {
        Screen s = screen(mc);
        if (!(s instanceof AbstractContainerScreen<?> container)) {
            check("container screen open for hoverslot " + invSlotIdx, false, String.valueOf(s));
            return;
        }
        Slot target = null;
        for (Slot slot : container.getMenu().slots) {
            if (slot.container == mc.player.getInventory() && slot.getContainerSlot() == invSlotIdx) {
                target = slot;
                break;
            }
        }
        if (target == null) {
            check("found player inventory slot " + invSlotIdx, false, "not in menu");
            return;
        }
        hoverSlot(mc, container, target, "player slot " + invSlotIdx);
    }

    private void hoverContainerSlot(Minecraft mc, int containerSlotIdx) throws ReflectiveOperationException {
        Screen s = screen(mc);
        if (!(s instanceof AbstractContainerScreen<?> container)) {
            check("container screen open for hovercontainer " + containerSlotIdx, false, String.valueOf(s));
            return;
        }
        Slot target = null;
        for (Slot slot : container.getMenu().slots) {
            if (slot.container != mc.player.getInventory() && slot.getContainerSlot() == containerSlotIdx) {
                target = slot;
                break;
            }
        }
        if (target == null) {
            check("found non-player container slot " + containerSlotIdx, false, "not in menu");
            return;
        }
        hoverSlot(mc, container, target, "container slot " + containerSlotIdx);
    }

    private void hoverMenuSlot(Minecraft mc, int menuSlotIdx) throws ReflectiveOperationException {
        Screen s = screen(mc);
        if (!(s instanceof AbstractContainerScreen<?> container)) {
            check("container screen open for hovermenu " + menuSlotIdx, false, String.valueOf(s));
            return;
        }
        var slots = container.getMenu().slots;
        if (menuSlotIdx < 0 || menuSlotIdx >= slots.size()) {
            check("valid menu slot " + menuSlotIdx, false, "size=" + slots.size());
            return;
        }
        hoverSlot(mc, container, slots.get(menuSlotIdx), "menu slot " + menuSlotIdx);
    }

    private void hoverSlot(Minecraft mc, AbstractContainerScreen<?> container, Slot target, String desc)
            throws ReflectiveOperationException {
        double[] center = SmokeVersion.slotCenter(container, target, screenOrigin);
        moveMouse(mc, center[0], center[1]);
        waitTicks = 4;
        report("hovered " + desc + " at gui=(" + center[0] + "," + center[1] + ")");
    }

    private void moveMouse(Minecraft mc, double gx, double gy) throws ReflectiveOperationException {
        Window w = mc.getWindow();
        lastX = gx;
        lastY = gy;
        double rx = gx * w.getScreenWidth() / w.getGuiScaledWidth();
        double ry = gy * w.getScreenHeight() / w.getGuiScaledHeight();
        SmokeVersion.move(mc, rx, ry);
    }

    private void shot(Minecraft mc, String name) {
        Path file = dir.resolve("shots").resolve(name + ".png");
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
        }
        SmokeVersion.screenshot(mc, image -> {
            try (image) {
                image.writeToFile(file);
                report("SHOT " + name + " " + image.getWidth() + "x" + image.getHeight()
                        + " gui=" + mc.getWindow().getGuiScale());
            } catch (IOException e) {
                errors++;
                report("ERROR screenshot " + file + ": " + e);
            }
        });
    }

    private String probe(Minecraft mc, String[] a) {
        return switch (a[1]) {
            case "sent" -> String.valueOf(sent.size());
            case "channel" -> String.valueOf(NoHotbarNeeded.serverHasChannel.getAsBoolean());
            case "screen" -> screenName(screen(mc));
            case "slotitem" -> itemId(mc.player.getInventory().getItem(Integer.parseInt(a[2])));
            case "slotcount" -> String.valueOf(mc.player.getInventory().getItem(Integer.parseInt(a[2])).getCount());
            case "headitem" -> itemId(mc.player.getItemBySlot(EquipmentSlot.HEAD));
            case "gclicked" -> String.valueOf(NoHotbarNeededClient.activateKey.consumeClick());
            case "usingitem" -> String.valueOf(mc.player.isUsingItem());
            case "atdeath" -> atDeath;
            case "hungry" -> String.valueOf(mc.player.getFoodData().needsFood());
            case "apicalls" -> String.valueOf(apiCallbackCalls.get());
            case "apislot" -> String.valueOf(apiCallbackLastSlot.get());
            case "hoveredslot" -> {
                Screen s = screen(mc);
                if (!(s instanceof AbstractContainerScreen<?> c)) yield "none";
                Slot slot = NoHotbarNeededClient.hoveredSlot.apply(c);
                yield slot == null ? "null" : String.valueOf(slot.getContainerSlot());
            }
            case "chestcount" -> {
                Screen s = screen(mc);
                if (!(s instanceof AbstractContainerScreen<?> c)) yield "-1";
                int idx = Integer.parseInt(a[2]);
                for (Slot slot : c.getMenu().slots) {
                    if (slot.container != mc.player.getInventory() && slot.getContainerSlot() == idx) {
                        yield String.valueOf(slot.getItem().getCount());
                    }
                }
                yield "-1";
            }
            default -> throw new IllegalArgumentException("unknown probe " + a[1]);
        };
    }

    private static String itemId(ItemStack stack) {
        return stack == null || stack.isEmpty() ? "minecraft:air" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static String screenName(Screen s) {
        if (s == null) return "none";
        if (s instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen) return "ContainerScreen";
        if (s instanceof InventoryScreen) return "InventoryScreen";
        return s.getClass().getSimpleName();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void wrapPackets() {
        if (wrapped) return;
        wrapped = true;
        Consumer<Object> toServer = (Consumer) NoHotbarNeeded.toServer;
        NoHotbarNeeded.toServer = p -> {
            sent.add(p.toString());
            toServer.accept(p);
        };
    }

    private void check(String what, boolean ok, String got) {
        if (ok) passes++;
        else fails++;
        report((ok ? "PASS " : "FAIL ") + section + ": " + what
                + (ok ? "" : "  -> got: " + got)
                + (ok && got != null && !got.isEmpty() ? "  (" + got + ")" : ""));
    }

    private synchronized void report(String msg) {
        LOG.info("[NHN-SMOKE] {}", msg);
        try {
            Files.writeString(out, msg + "\n", StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }
}
