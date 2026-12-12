package com.drehverschluss.flaskborne.screen;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.api.FlaskView;
import com.drehverschluss.flaskborne.config.FlaskborneClientConfig;
import com.drehverschluss.flaskborne.flask.FlaskComponents;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.FlaskEffects;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.hud.ExternalFlaskDisplay;
import com.drehverschluss.flaskborne.hud.FlaskHud;
import com.drehverschluss.flaskborne.hud.FlaskHudLayout;
import com.drehverschluss.flaskborne.hud.FlaskHudRenderer;
import com.drehverschluss.flaskborne.hud.HudAnchor;
import com.drehverschluss.flaskborne.platform.Services;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Layout editor of the flask HUD element (Perilscope's HudEditScreen, cut down to one element): drag it with the mouse
 * (snaps to the edges and the middle, Shift: no snapping), arrow keys move it by 1 (Shift: 10), "Reset" puts it back at
 * its default place. Shows the player's slots with sample flasks in the empty ones, or two sample slots without a world.
 * The position is in effect at once and written when the screen closes. While another mod shows the flasks (API), the
 * screen only says so (pattern of RunelessRPG's ManaHudEditScreen).
 */
public final class FlaskHudEditScreen extends Screen {
    private static final int SNAP_DISTANCE = 4;
    private static final int BUTTON_WIDTH = 90;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BACKGROUND_COLOR = 0x50000000;
    private static final int OUTLINE_COLOR = 0xFFFFFFFF;
    private static final int IDLE_OUTLINE_COLOR = 0x60FFFFFF;
    private static final int SELECTED_OUTLINE_COLOR = 0xFFFFFF55;
    private static final int GUIDE_COLOR = 0xA0FFFF55;

    @Nullable
    private final Screen parent;
    private boolean dragging;
    private boolean selected;
    private int grabOffsetX;
    private int grabOffsetY;
    private int guideX = -1;
    private int guideY = -1;
    @Nullable
    private String externalId;
    @Nullable
    private MultiLineLabel externalNote;
    private int noteY;

    public FlaskHudEditScreen(@Nullable Screen parent) {
        super(Component.translatable("flaskborne.editor.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        externalId = ExternalFlaskDisplay.modId();
        if (externalId != null) {
            dragging = false;
            selected = false;
            externalNote = MultiLineLabel.create(font, Component.translatable("flaskborne.editor.external",
                    Services.PLATFORM.modName(externalId)), width - 20);
            noteY = height / 2 - 30;
            addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                    .bounds((width - BUTTON_WIDTH) / 2, noteY + externalNote.getLineCount() * font.lineHeight + 8, BUTTON_WIDTH,
                            BUTTON_HEIGHT).build());
            return;
        }
        externalNote = null;
        int bottomY = height - BUTTON_HEIGHT - 8;
        addRenderableWidget(Button.builder(Component.translatable("flaskborne.editor.reset"), button -> {
                    FlaskborneClientConfig.previewLayout(FlaskborneClientConfig.ANCHOR.defaultValue(),
                            FlaskborneClientConfig.OFFSET_X.defaultValue(), FlaskborneClientConfig.OFFSET_Y.defaultValue());
                    selected = false;
                })
                .bounds(width / 2 - BUTTON_WIDTH - 2, bottomY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width / 2 + 2, bottomY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    @Override
    public void tick() {
        // the other mod can take over or give back the display while the editor is open
        if (!Objects.equals(externalId, ExternalFlaskDisplay.modId())) {
            rebuildWidgets();
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // no blur: the HUD has to stay visible
        graphics.fill(0, 0, width, height, BACKGROUND_COLOR);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (externalNote != null) {
            externalNote.renderCentered(graphics, width / 2, noteY);
            return;
        }
        List<FlaskHudRenderer.Slot> slots = previewSlots();
        FlaskHudLayout.Bounds bounds = bounds(slots.size());
        FlaskHudRenderer.render(graphics, slots, FlaskHud.style(), bounds.x(), bounds.y());
        boolean hover = bounds.contains(mouseX, mouseY);
        graphics.renderOutline(bounds.x() - 1, bounds.y() - 1, bounds.width() + 2, bounds.height() + 2,
                selected ? SELECTED_OUTLINE_COLOR : hover ? OUTLINE_COLOR : IDLE_OUTLINE_COLOR);
        if (guideX >= 0) {
            graphics.vLine(guideX, 0, height, GUIDE_COLOR);
        }
        if (guideY >= 0) {
            graphics.hLine(0, width, guideY, GUIDE_COLOR);
        }
        // at the top: the element is often dragged to the middle of the screen
        int hintY = 8;
        graphics.drawCenteredString(font, Component.translatable("flaskborne.editor.hint.mouse"), width / 2, hintY, 0xFFFFFFFF);
        graphics.drawCenteredString(font, Component.translatable("flaskborne.editor.hint.keys"), width / 2,
                hintY + font.lineHeight + 2, 0xFFAAAAAA);
        if (!FlaskborneClientConfig.enabled()) {
            graphics.drawCenteredString(font, Component.translatable("flaskborne.editor.hud_off"), width / 2,
                    hintY + 2 * (font.lineHeight + 2), 0xFFFFFF55);
        }
    }

    private FlaskHudLayout.Bounds bounds(int slots) {
        return FlaskHudLayout.bounds(slots, FlaskborneClientConfig.frameStyle(), FlaskborneClientConfig.anchor(),
                FlaskborneClientConfig.offsetX(), FlaskborneClientConfig.offsetY(), width, height);
    }

    private int slotCount() {
        int count = minecraft.player == null ? 0 : Services.SLOTS.count(minecraft.player);
        return count > 0 ? count : FlaskHudLayout.SAMPLE_SLOTS;
    }

    /** The player's slots; an empty slot (or no world) shows a sample flask, so the editor always shows something. */
    private List<FlaskHudRenderer.Slot> previewSlots() {
        int count = slotCount();
        List<FlaskHudRenderer.Slot> slots = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            FlaskView view = FlaskView.EMPTY;
            if (minecraft.player != null && i < Services.SLOTS.count(minecraft.player)) {
                view = com.drehverschluss.flaskborne.flask.FlaskViews.of(minecraft.player, i);
            }
            if (view.isEmpty()) {
                view = sample(i);
            }
            slots.add(new FlaskHudRenderer.Slot(view, FlaskHud.keyHint(i)));
        }
        return slots;
    }

    /** Sample: slot 1 a life flask at two thirds with a running effect, the others a mana or life vial with too few charges. */
    private static FlaskView sample(int slot) {
        boolean first = slot == 0;
        String id = first ? "life_overtime_t1" : FlaskEffects.MANA.available() ? "mana_instant_t1" : "life_instant_t1";
        ResourceKey<FlaskDefinition> key = ResourceKey.create(FlaskComponents.REGISTRY, Constants.id(id));
        ItemStack stack = Flasks.create(key);
        int color = id.startsWith("mana") ? FlaskEffects.MANA.color() : FlaskEffects.LIFE.color();
        return first
                ? new FlaskView(slot, stack, true, key.location(), FlaskEffects.LIFE.id(), color, 20, 30, 10, true, false, true, 36, 60, 0.6f,
                        5, 0.25f)
                : new FlaskView(slot, stack, true, key.location(), id.startsWith("mana") ? FlaskEffects.MANA.id() : FlaskEffects.LIFE.id(),
                        color, 10, 30, 15, false, false, false, 0, 0, 0f, 3, 0.15f);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (externalNote != null) {
            return false;
        }
        FlaskHudLayout.Bounds bounds = bounds(slotCount());
        selected = bounds.contains(mouseX, mouseY);
        if (selected && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            dragging = true;
            grabOffsetX = (int) mouseX - bounds.x();
            grabOffsetY = (int) mouseY - bounds.y();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!dragging || button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
        FlaskHudLayout.Bounds bounds = bounds(slotCount());
        int x = (int) mouseX - grabOffsetX;
        int y = (int) mouseY - grabOffsetY;
        guideX = -1;
        guideY = -1;
        if (!hasShiftDown()) {
            x = snap(x, bounds.width(), width, true);
            y = snap(y, bounds.height(), height, false);
        }
        moveTo(x, y, bounds);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            dragging = false;
            guideX = -1;
            guideY = -1;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (externalNote == null && selected) {
            int step = hasShiftDown() ? 10 : 1;
            int dx = 0;
            int dy = 0;
            switch (keyCode) {
                case GLFW.GLFW_KEY_LEFT -> dx = -step;
                case GLFW.GLFW_KEY_RIGHT -> dx = step;
                case GLFW.GLFW_KEY_UP -> dy = -step;
                case GLFW.GLFW_KEY_DOWN -> dy = step;
                default -> {
                    return super.keyPressed(keyCode, scanCode, modifiers);
                }
            }
            FlaskHudLayout.Bounds bounds = bounds(slotCount());
            moveTo(bounds.x() + dx, bounds.y() + dy, bounds);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /**
     * Moves the element's top left corner to {@code (x, y)} (kept on screen) with the anchor of the screen third it is in,
     * so it keeps its place relative to that corner or edge when the window or the GUI scale changes (Perilscope).
     */
    private void moveTo(int x, int y, FlaskHudLayout.Bounds bounds) {
        int w = bounds.width();
        int h = bounds.height();
        int cx = Mth.clamp(x, 0, Math.max(0, width - w));
        int cy = Mth.clamp(y, 0, Math.max(0, height - h));
        HudAnchor anchor = HudAnchor.nearest(cx + w / 2, cy + h / 2, width, height);
        FlaskborneClientConfig.previewLayout(anchor, anchor.offsetX(cx, width, w), anchor.offsetY(cy, height, h));
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        FlaskborneClientConfig.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Snaps to the screen edges and the middle and remembers the guide line to draw (Perilscope). */
    private int snap(int position, int size, int screenSize, boolean horizontal) {
        int[] targets = {0, (screenSize - size) / 2, screenSize - size};
        int best = position;
        int bestDistance = SNAP_DISTANCE + 1;
        int bestGuide = -1;
        for (int target : targets) {
            int distance = Math.abs(position - target);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = target;
                bestGuide = target == 0 ? 0 : target == screenSize - size ? screenSize - 1 : screenSize / 2;
            }
        }
        if (bestDistance <= SNAP_DISTANCE) {
            if (horizontal) {
                guideX = bestGuide;
            } else {
                guideY = bestGuide;
            }
        }
        return Mth.clamp(best, 0, Math.max(0, screenSize - size));
    }
}
