package com.machinera.mhera.gui;

import static com.machinera.mhera.gui.AccessLayout.ENTRY_HEIGHT;
import static com.machinera.mhera.gui.AccessLayout.ENTRY_WIDTH;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.gui.AccessLayout.Rect;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** One modal editor in the existing device menu. Only server state lights the selectors. */
final class AccessPanel {
    static final int ENTRY_GUTTER = ENTRY_WIDTH + 8;
    // Above item stacks, below native tooltips on depth-based clients.
    static final int FOREGROUND_Z = 260;
    private static final int GEAR_SIZE = 16;
    private static final String KEY = "gui.mhera.access.";
    private static final String[] FACES = {"up", "down", "left", "right", "front", "back"};
    private static final MachineAccess.Mode[] MODES = {
        MachineAccess.Mode.FULL,
        MachineAccess.Mode.INPUT,
        MachineAccess.Mode.OUTPUT,
        MachineAccess.Mode.BLOCKED
    };
    private static final int CHANNELS = 3;

    private final DeviceAccessMenu menu;
    private final IntConsumer publish;
    private final Button entry;
    private final List<Button> choices = new ArrayList<>();
    private final Component[] relative = new Component[FACES.length];
    private final Component[] world = new Component[FACES.length];
    private final Component[] captions = new Component[MODES.length];
    private AccessLayout layout;
    private Component facing;
    private boolean open;
    private int page;
    private int focus = -1;
    private boolean keyboard;
    private int pointerX;
    private int pointerY;
    private int screenWidth;
    private int screenHeight;
    private Rect entryBounds;
    private int lastState = -1;
    private int lastChannel = -1;

    AccessPanel(DeviceAccessMenu menu, IntConsumer publish) {
        this.menu = menu;
        this.publish = publish;
        entry =
                new PanelButton(
                        0, 0, ENTRY_WIDTH, ENTRY_HEIGHT, message("button"), button -> open());
        for (int i = 0; i < FACES.length; i++) relative[i] = message("relative." + FACES[i]);
        for (int i = 0; i < MODES.length; i++)
            captions[i] = message("mode." + MODES[i].name().toLowerCase(Locale.ROOT));
    }

    private static Component message(String path, Object... args) {
        return Component.translatable(KEY + path, args);
    }

    Button entry() {
        return entry;
    }

    boolean isOpen() {
        return open;
    }

    void move(int screenWidth, int screenHeight, int panelRight, int panelTop, int panelHeight) {
        entryBounds = AccessLayout.entry(screenHeight, panelRight, panelTop, panelHeight);
        DeviceScreen.moveAccessWidget(entry, entryBounds.x(), entryBounds.y());
        if (this.screenWidth != screenWidth || this.screenHeight != screenHeight) {
            this.screenWidth = screenWidth;
            this.screenHeight = screenHeight;
            layout = AccessLayout.fit(screenWidth, screenHeight);
            focus = -1;
            lastState = -1;
        }
        if (open && (lastState != menu.accessData() || lastChannel != menu.accessChannel()))
            rebuild();
    }

    Rect2i exclusionArea() {
        var area = layout.exclusion(entryBounds, open);
        return new Rect2i(area.x(), area.y(), area.w(), area.h());
    }

    private void open() {
        open = true;
        page = 0;
        focus = -1;
        keyboard = false;
        rebuild();
    }

    private void close() {
        open = false;
        choices.clear();
    }

    private int pages() {
        return FACES.length / layout.rows();
    }

    private void page(int direction) {
        int next = Math.max(0, Math.min(pages() - 1, page + direction));
        if (next == page) return;
        page = next;
        focus = -1;
        rebuild();
    }

    private void rebuild() {
        choices.clear();
        lastState = menu.accessData();
        lastChannel = menu.accessChannel();
        page = Math.min(page, pages() - 1);
        var front = DeviceAccessMenu.accessFront(lastState);
        facing = message("facing", message("world." + front.getName()));
        for (int i = 0; i < CHANNELS; i++) {
            int choice = i;
            button(
                    layout.channel(i),
                    message("channel." + i),
                    () -> publish.accept(DeviceAccessMenu.channelButton(choice)),
                    true);
        }
        for (int row = 0; row < layout.rows(); row++) {
            int face = row + page * layout.rows();
            var direction = MachineAccess.worldSide(front, face);
            world[face] = message("world." + direction.getName());
            for (int column = 0; column < MODES.length; column++) {
                int assignment = DeviceAccessMenu.accessButton(face, MODES[column].ordinal());
                var caption = message("selection", relative[face], world[face], captions[column]);
                button(
                        layout.mode(row, column),
                        caption,
                        () -> publish.accept(assignment),
                        DeviceAccessMenu.accessEditable(lastState));
            }
        }
        if (pages() > 1) {
            button(layout.pageButton(false), message("previous"), () -> page(-1), page > 0);
            button(layout.pageButton(true), message("next"), () -> page(1), page + 1 < pages());
        }
        button(layout.done(), message("done"), this::close, true);
        if (focus >= 0 && (focus >= choices.size() || !choices.get(focus).active)) focus = -1;
    }

    private void button(Rect rect, Component label, Runnable action, boolean enabled) {
        var button =
                new PanelButton(rect.x(), rect.y(), rect.w(), rect.h(), label, b -> action.run());
        button.active = enabled;
        choices.add(button);
    }

    private int hovered(double x, double y) {
        for (int i = 0; i < choices.size(); i++) {
            var button = choices.get(i);
            if (button.active && button.isMouseOver(x, y)) return i;
        }
        return -1;
    }

    Button at(double x, double y) {
        if (!open) return entry.isMouseOver(x, y) ? entry : null;
        keyboard = false;
        focus = hovered(x, y);
        return focus < 0 ? null : choices.get(focus);
    }

    void draw(PanelCanvas canvas, int x, int y) {
        if (pointerX != x || pointerY != y) keyboard = false;
        pointerX = x;
        pointerY = y;
        int hot = keyboard ? focus : hovered(x, y);
        canvas.fill(0, 0, screenWidth, screenHeight, 0xb00a111b);
        canvas.frame(layout.left(), layout.top(), layout.width(), layout.height());
        AccessArtwork.header(
                canvas, layout, message("title"), DeviceAccessMenu.accessFront(lastState), facing);
        for (int i = 0; i < CHANNELS; i++) {
            AccessArtwork.channel(
                    canvas,
                    layout.channel(i),
                    i,
                    choices.get(i).getMessage(),
                    i == lastChannel,
                    hot == i);
        }
        AccessArtwork.headings(canvas, layout, message("side"), message("world"), captions);
        boolean editable = DeviceAccessMenu.accessEditable(lastState);
        for (int row = 0; row < layout.rows(); row++) {
            int face = row + page * layout.rows();
            int start = CHANNELS + row * MODES.length;
            boolean active = hot >= start && hot < start + MODES.length;
            AccessArtwork.face(canvas, layout, row, face, relative[face], world[face], active);
            int current = DeviceAccessMenu.accessMode(lastState, face);
            for (int column = 0; column < MODES.length; column++) {
                AccessArtwork.mode(
                        canvas,
                        layout.mode(row, column),
                        column,
                        current == MODES[column].ordinal(),
                        hot == start + column,
                        editable);
            }
        }
        if (pages() > 1) {
            AccessArtwork.control(
                    canvas,
                    layout.pageButton(false),
                    message("previous"),
                    hot == choices.size() - 3,
                    page > 0,
                    false);
            AccessArtwork.control(
                    canvas,
                    layout.pageButton(true),
                    message("next"),
                    hot == choices.size() - 2,
                    page + 1 < pages(),
                    false);
            canvas.text(
                    message("page", page + 1, pages()),
                    layout.start() + 39,
                    layout.done().y() + 6,
                    AccessArtwork.TEXT,
                    true);
        }
        var hint = isMode(hot) ? choices.get(hot).getMessage() : message("automation");
        AccessArtwork.hint(
                canvas, layout, editable ? hint : message("readonly"), editable, pages() > 1);
        AccessArtwork.control(
                canvas, layout.done(), message("done"), hot == choices.size() - 1, true, true);
    }

    void drawGear(PanelCanvas canvas, boolean hovered, boolean focused) {
        int entryLeft = entryBounds.x();
        int entryTop = entryBounds.y();
        int right = entryLeft + ENTRY_WIDTH;
        int bottom = entryTop + ENTRY_HEIGHT;
        int border = focused ? 0xfff3d888 : hovered ? 0xffeef4f4 : 0xff9ca9ad;
        canvas.fill(entryLeft, entryTop, right, bottom, 0xff27313a);
        canvas.fill(entryLeft + 1, entryTop + 1, right - 1, bottom - 1, border);
        canvas.fill(entryLeft + 2, entryTop + 2, right - 2, bottom - 2, 0xff46565d);
        canvas.blit(
                "icons/side_access_gear",
                entryLeft + (ENTRY_WIDTH - GEAR_SIZE) / 2,
                entryTop + (ENTRY_HEIGHT - GEAR_SIZE) / 2,
                0,
                0,
                GEAR_SIZE,
                GEAR_SIZE,
                GEAR_SIZE,
                GEAR_SIZE);
    }

    void key(int key, boolean reverse, Consumer<Button> activate) {
        keyboard = true;
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE -> close();
            case GLFW.GLFW_KEY_TAB -> seek(reverse ? -1 : 1);
            case GLFW.GLFW_KEY_LEFT -> seek(-1);
            case GLFW.GLFW_KEY_RIGHT -> seek(1);
            case GLFW.GLFW_KEY_UP -> vertical(-1);
            case GLFW.GLFW_KEY_DOWN -> vertical(1);
            case GLFW.GLFW_KEY_PAGE_UP -> page(-1);
            case GLFW.GLFW_KEY_PAGE_DOWN -> page(1);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
                if (focus >= 0 && choices.get(focus).active) activate.accept(choices.get(focus));
            }
            default -> {}
        }
    }

    private boolean isMode(int index) {
        return index >= CHANNELS && index < CHANNELS + layout.rows() * MODES.length;
    }

    private void vertical(int direction) {
        if (!isMode(focus)) {
            seek(direction);
            return;
        }
        int target = focus + direction * MODES.length;
        if (isMode(target)) {
            focus = target;
        } else if (direction > 0) {
            focus = choices.size() - 1;
        } else {
            focus = lastChannel;
        }
    }

    private void seek(int direction) {
        int start = focus < 0 && direction < 0 ? 0 : focus;
        for (int step = 1; step <= choices.size(); step++) {
            int index = Math.floorMod(start + direction * step, choices.size());
            if (choices.get(index).active) {
                focus = index;
                return;
            }
        }
    }
}
