package com.example.cmdbinder.gui;

import com.example.cmdbinder.Config;
import com.example.cmdbinder.HudRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Mouse;

import java.io.IOException;

/** HUD 布局编辑：顶部信息带与底部工具带严格居中，HUD 组件带 1px 对齐框 */
public class GuiHudLayout extends GuiScreen {
    private static final int HEADER_H = 76;
    private static final int TOOLBAR_H = 72;
    private static final int TITLE_Y = 14;
    private static final int SUBTITLE_Y = 30;
    private static final int STATUS_Y = 50;

    private static final int BTN_PLUS = 0;
    private static final int BTN_MINUS = 1;
    private static final int BTN_RESET = 2;
    private static final int BTN_TOGGLE = 3;
    private static final int BTN_DONE = 4;

    private boolean dragging = false;
    private int dragOffX = 0;
    private int dragOffY = 0;
    private ScaledResolution sr;

    private final GuiScreen parent;

    public GuiHudLayout(GuiScreen parent) {
        this.parent = parent;
    }

    /** HUD 显示的按键文本 */
    public static String keyText(int keyCode) {
        return GuiBinder.keyLabel(keyCode);
    }

    @Override
    public void initGui() {
        int y = this.height - 42;
        this.buttonList.clear();
        // [缩小 64][放大 64][重置位置 88][HUD 开关 80][完成 64]，整组 392px 精确居中
        int[] bx = UiLayout.rowX(this.width, 64, 64, 88, 80, 64);
        this.buttonList.add(new GuiButton(BTN_MINUS, bx[0], y, 64, UiLayout.BTN_H, "缩小 -"));
        this.buttonList.add(new GuiButton(BTN_PLUS, bx[1], y, 64, UiLayout.BTN_H, "放大 +"));
        this.buttonList.add(new GuiButton(BTN_RESET, bx[2], y, 88, UiLayout.BTN_H, "重置位置"));
        this.buttonList.add(new GuiButton(BTN_TOGGLE, bx[3], y, 80, UiLayout.BTN_H,
                Config.hudEnabled ? "HUD: 开" : "HUD: 关"));
        this.buttonList.add(new GuiButton(BTN_DONE, bx[4], y, 64, UiLayout.BTN_H, "完成"));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();

        drawCenteredString(this.fontRenderer, TextFormatting.GOLD + "HUD 布局调整",
                this.width / 2, TITLE_Y, 0xFFFFFF);
        drawCenteredString(this.fontRenderer, TextFormatting.GRAY + "拖动组件改位置 · 滚轮缩放 · 下方按钮微调",
                this.width / 2, SUBTITLE_Y, 0xFFFFFF);
        drawCenteredString(this.fontRenderer,
                "缩放 " + String.format("%.1f", Config.hudScale) + " ×    ·    位置 ("
                        + (Config.hudX < 0 ? "默认" : Config.hudX) + ", "
                        + (Config.hudY < 0 ? "默认" : Config.hudY) + ")",
                this.width / 2, STATUS_Y, 0xFFFFFF);
        UiLayout.divider(16, this.width - 32, HEADER_H);
        UiLayout.divider(16, this.width - 32, this.height - TOOLBAR_H);

        sr = new ScaledResolution(mc);
        HudRenderer.draw(mc, sr, Config.hudX, Config.hudY, Config.hudScale);
        drawHudOutline();

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    /** 组件对齐框：紧贴 HUD 外缘 1px，四角 6px 标记，方便判断居中与边距 */
    private void drawHudOutline() {
        int[] size = HudRenderer.panelSize(mc);
        float s = Config.hudScale;
        int x = Config.hudX, y = Config.hudY;
        if (x < 0 || y < 0) {
            int[] p = HudRenderer.resolvePos(mc, sr);
            x = p[0];
            y = p[1];
        }
        int w = (int) Math.ceil(size[0] * s);
        int h = (int) Math.ceil(size[1] * s);
        int color = 0xFFFFD54F;
        drawRect(x - 1, y - 1, x + w + 1, y, color);
        drawRect(x - 1, y + h, x + w + 1, y + h + 1, color);
        drawRect(x - 1, y, x, y + h, color);
        drawRect(x + w, y, x + w + 1, y + h, color);

        int tick = 6;
        drawRect(x - 2, y - 2, x + tick, y - 1, color);
        drawRect(x - 2, y - 2, x - 1, y + tick, color);
        drawRect(x + w - tick, y - 2, x + w + 2, y - 1, color);
        drawRect(x + w + 1, y - 2, x + w + 2, y + tick, color);
        drawRect(x - 2, y + h + 1, x + tick, y + h + 2, color);
        drawRect(x - 2, y + h - tick, x - 1, y + h + 2, color);
        drawRect(x + w - tick, y + h + 1, x + w + 2, y + h + 2, color);
        drawRect(x + w + 1, y + h - tick, x + w + 2, y + h + 2, color);
    }

    private boolean overHud(int mx, int my) {
        int[] size = HudRenderer.panelSize(mc);
        float s = Config.hudScale;
        int x = Config.hudX, y = Config.hudY;
        if (x < 0 || y < 0) {
            int[] p = HudRenderer.resolvePos(mc, sr);
            x = p[0];
            y = p[1];
        }
        return mx >= x && mx <= x + size[0] * s && my >= y && my <= y + size[1] * s;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) {
            return;
        }
        if (overHud(mouseX, mouseY)) {
            int x = Config.hudX, y = Config.hudY;
            if (x < 0 || y < 0) {
                int[] p = HudRenderer.resolvePos(mc, sr);
                x = p[0];
                y = p[1];
            }
            dragging = true;
            dragOffX = mouseX - x;
            dragOffY = mouseY - y;
            Config.hudX = x;
            Config.hudY = y;
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (dragging) {
            Config.hudX = mouseX - dragOffX;
            Config.hudY = mouseY - dragOffY;
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        if (dragging) {
            dragging = false;
            Config.save();
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            Config.hudScale = Config.clampScale(Config.hudScale + (wheel > 0 ? 0.1F : -0.1F));
            Config.save();
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == org.lwjgl.input.Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(parent);
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case BTN_PLUS:
                Config.hudScale = Config.clampScale(Config.hudScale + 0.1F);
                Config.save();
                break;
            case BTN_MINUS:
                Config.hudScale = Config.clampScale(Config.hudScale - 0.1F);
                Config.save();
                break;
            case BTN_RESET:
                Config.hudX = -1;
                Config.hudY = -1;
                Config.hudScale = 1.0F;
                Config.save();
                break;
            case BTN_TOGGLE:
                Config.hudEnabled = !Config.hudEnabled;
                button.displayString = Config.hudEnabled ? "HUD: 开" : "HUD: 关";
                Config.save();
                break;
            case BTN_DONE:
                Config.save();
                this.mc.displayGuiScreen(parent);
                break;
            default:
                break;
        }
    }
}
