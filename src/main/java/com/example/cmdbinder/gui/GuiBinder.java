package com.example.cmdbinder.gui;

import com.example.cmdbinder.CommandBinding;
import com.example.cmdbinder.Config;
import com.example.cmdbinder.HudRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.List;

/** 指令绑定主界面：460px 居中面板 + 固定列宽列表 + 两组精确居中的按钮 */
public class GuiBinder extends GuiScreen {
    private static final int ROWS_PER_PAGE = 8;

    /* 面板垂直节奏（相对 panelTop） */
    private static final int PANEL_H = 314;
    private static final int SUBTITLE_Y = 30;
    private static final int DIVIDER_TOP = 42;
    private static final int HINT_Y = 56;
    private static final int DIVIDER_LIST = 68;
    private static final int LIST_TOP = 74;
    private static final int NAV_Y = 256;
    private static final int BOTTOM_Y = 282;

    /* 列表列偏移（相对 panelLeft），所有行共用，保证纵列对齐 */
    private static final int COL_ICON = 12;
    private static final int COL_STATUS = 34;
    private static final int COL_KEY = 48;
    private static final int COL_LABEL = 94;
    private static final int COL_CMD = 220;
    private static final int COL_LABEL_W = 120;
    private static final int COL_CMD_W = 216;

    private static final int BTN_ADD = 0;
    private static final int BTN_EDIT = 1;
    private static final int BTN_DELETE = 2;
    private static final int BTN_TOGGLE = 3;
    private static final int BTN_CONFIG_KEY = 4;
    private static final int BTN_DONE = 5;
    private static final int BTN_PREV = 6;
    private static final int BTN_NEXT = 7;
    private static final int BTN_UP = 8;
    private static final int BTN_DOWN = 9;
    private static final int BTN_HUD_LAYOUT = 10;

    private int page = 0;
    private int selected = -1;
    private boolean capturingConfigKey = false;

    private int panelLeft;
    private int panelTop;

    @Override
    public void initGui() {
        panelLeft = UiLayout.centerX(this.width, UiLayout.PANEL_W);
        panelTop = Math.max(4, UiLayout.centerX(this.height, PANEL_H));

        this.buttonList.clear();

        // 翻页行：整组 336px，左右各 62px 留白
        int[] navX = UiLayout.rowX(this.width, 60, 100, 92, 60);
        this.buttonList.add(new GuiButton(BTN_PREV, navX[0], panelTop + NAV_Y, 60, 18, "上一页"));
        this.buttonList.add(new GuiButton(BTN_HUD_LAYOUT, navX[1], panelTop + NAV_Y, 100, 18, "HUD 布局..."));
        this.buttonList.add(new GuiButton(BTN_CONFIG_KEY, navX[2], panelTop + NAV_Y, 92, 18, "配置键..."));
        this.buttonList.add(new GuiButton(BTN_NEXT, navX[3], panelTop + NAV_Y, 60, 18, "下一页"));

        // 操作行：整组 424px，左右各 18px 留白
        int[] bottomX = UiLayout.rowX(this.width, 56, 56, 56, 36, 36, 84, 64);
        this.buttonList.add(new GuiButton(BTN_ADD, bottomX[0], panelTop + BOTTOM_Y, 56, UiLayout.BTN_H, "添加"));
        this.buttonList.add(new GuiButton(BTN_EDIT, bottomX[1], panelTop + BOTTOM_Y, 56, UiLayout.BTN_H, "编辑"));
        this.buttonList.add(new GuiButton(BTN_DELETE, bottomX[2], panelTop + BOTTOM_Y, 56, UiLayout.BTN_H, "删除"));
        this.buttonList.add(new GuiButton(BTN_UP, bottomX[3], panelTop + BOTTOM_Y, 36, UiLayout.BTN_H, "↑"));
        this.buttonList.add(new GuiButton(BTN_DOWN, bottomX[4], panelTop + BOTTOM_Y, 36, UiLayout.BTN_H, "↓"));
        this.buttonList.add(new GuiButton(BTN_TOGGLE, bottomX[5], panelTop + BOTTOM_Y, 84, UiLayout.BTN_H, "启用/停用"));
        this.buttonList.add(new GuiButton(BTN_DONE, bottomX[6], panelTop + BOTTOM_Y, 64, UiLayout.BTN_H, "完成"));
    }

    private int maxPage() {
        return Math.max(0, (Config.bindings.size() - 1) / ROWS_PER_PAGE);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        UiLayout.panel(panelLeft, panelTop, UiLayout.PANEL_W, PANEL_H);

        drawCenteredString(this.fontRenderer, TextFormatting.GOLD + "Command Binder · 指令绑定",
                this.width / 2, panelTop + UiLayout.TITLE_Y, 0xFFFFFF);
        drawCenteredString(this.fontRenderer, TextFormatting.GRAY + "↑↓调整顺序 · 编辑可设图标 · Ctrl 拖动 HUD / Ctrl+滚轮缩放",
                this.width / 2, panelTop + SUBTITLE_Y, 0xFFFFFF);
        UiLayout.divider(panelLeft + UiLayout.PAD, UiLayout.PANEL_W - UiLayout.PAD * 2, panelTop + DIVIDER_TOP);

        String keyName = capturingConfigKey
                ? TextFormatting.YELLOW + "请按一个键..."
                : TextFormatting.AQUA + keyLabel(Config.configKey);
        drawCenteredString(this.fontRenderer, "打开配置界面: " + keyName
                        + TextFormatting.DARK_GRAY + "    ·    第 " + (page + 1) + " / " + (maxPage() + 1) + " 页",
                this.width / 2, panelTop + HINT_Y, 0xFFFFFF);
        UiLayout.divider(panelLeft + UiLayout.PAD, UiLayout.PANEL_W - UiLayout.PAD * 2, panelTop + DIVIDER_LIST);

        List<CommandBinding> list = Config.bindings;
        int start = page * ROWS_PER_PAGE;
        for (int i = 0; i < ROWS_PER_PAGE; i++) {
            int index = start + i;
            int y = panelTop + LIST_TOP + i * UiLayout.ROW_H;

            int rowLeft = panelLeft + 8;
            int rowRight = panelLeft + UiLayout.PANEL_W - 8;
            drawRect(rowLeft, y - 2, rowRight, y + UiLayout.ROW_H - 2, 0x44FFFFFF);
            if (index == selected) {
                drawRect(rowLeft, y - 2, rowRight, y + UiLayout.ROW_H - 2, 0x668888FF);
            }
            // 列分隔线：与文字同高，强化整齐感
            drawRect(panelLeft + COL_LABEL - 6, y, panelLeft + COL_LABEL - 5, y + 18, 0x22FFFFFF);
            drawRect(panelLeft + COL_CMD - 6, y, panelLeft + COL_CMD - 5, y + 18, 0x22FFFFFF);

            if (index >= list.size()) {
                continue;
            }
            CommandBinding b = list.get(index);
            ItemStack stack = HudRenderer.stackFor(b.iconItem);
            if (stack != null) {
                RenderHelper.enableGUIStandardItemLighting();
                GlStateManager.enableRescaleNormal();
                mc.getRenderItem().renderItemAndEffectIntoGUI(stack, panelLeft + COL_ICON, y + 2);
                GlStateManager.disableRescaleNormal();
                RenderHelper.disableStandardItemLighting();
            }

            String status = b.enabled ? TextFormatting.GREEN + "●" : TextFormatting.RED + "●";
            drawString(this.fontRenderer, status, panelLeft + COL_STATUS, y + 6, 0xFFFFFF);
            drawString(this.fontRenderer, TextFormatting.YELLOW + keyLabel(b.keyCode),
                    panelLeft + COL_KEY, y + 6, 0xFFFFFF);
            drawString(this.fontRenderer, fit(b.label, COL_LABEL_W),
                    panelLeft + COL_LABEL, y + 6, 0xFFFFFF);

            String hudMark = b.showHud ? "" : TextFormatting.DARK_GRAY + "[隐]";
            drawString(this.fontRenderer, fit(b.command, COL_CMD_W) + hudMark,
                    panelLeft + COL_CMD, y + 6, 0xFFFFFF);
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private String fit(String s, int maxWidth) {
        if (s == null) {
            return "";
        }
        if (this.fontRenderer.getStringWidth(s) <= maxWidth) {
            return s;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            sb.append(s.charAt(i));
            if (this.fontRenderer.getStringWidth(sb.toString() + "...") > maxWidth) {
                sb.deleteCharAt(sb.length() - 1);
                break;
            }
        }
        return sb.toString() + "...";
    }

    public static String keyLabel(int keyCode) {
        if (keyCode <= 0) {
            return "未绑定";
        }
        String name = Keyboard.getKeyName(keyCode);
        return name == null || name.isEmpty() ? ("键码" + keyCode) : name;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) {
            return;
        }
        List<CommandBinding> list = Config.bindings;
        int start = page * ROWS_PER_PAGE;
        for (int i = 0; i < ROWS_PER_PAGE; i++) {
            int index = start + i;
            if (index >= list.size()) {
                break;
            }
            int y = panelTop + LIST_TOP + i * UiLayout.ROW_H;
            if (mouseX >= panelLeft + 8 && mouseX <= panelLeft + UiLayout.PANEL_W - 8
                    && mouseY >= y - 2 && mouseY <= y + UiLayout.ROW_H - 2) {
                selected = index;
                return;
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (capturingConfigKey) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                capturingConfigKey = false;
            } else {
                Config.configKey = keyCode;
                Config.save();
                capturingConfigKey = false;
            }
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        List<CommandBinding> list = Config.bindings;
        switch (button.id) {
            case BTN_ADD:
                if (Config.canAdd()) {
                    list.add(new CommandBinding(0, "", "", true));
                    selected = list.size() - 1;
                    page = maxPage();
                    Config.save();
                }
                break;
            case BTN_EDIT:
                if (selected >= 0 && selected < list.size()) {
                    this.mc.displayGuiScreen(new GuiEditBinding(this, selected));
                }
                break;
            case BTN_DELETE:
                if (selected >= 0 && selected < list.size()) {
                    list.remove(selected);
                    selected = -1;
                    if (page > maxPage()) {
                        page = maxPage();
                    }
                    Config.save();
                }
                break;
            case BTN_TOGGLE:
                if (selected >= 0 && selected < list.size()) {
                    CommandBinding b = list.get(selected);
                    b.enabled = !b.enabled;
                    Config.save();
                }
                break;
            case BTN_CONFIG_KEY:
                capturingConfigKey = true;
                break;
            case BTN_HUD_LAYOUT:
                this.mc.displayGuiScreen(new GuiHudLayout(this));
                break;
            case BTN_UP:
                if (selected > 0) {
                    Config.move(selected, -1);
                    selected--;
                }
                break;
            case BTN_DOWN:
                if (selected >= 0 && selected < list.size() - 1) {
                    Config.move(selected, 1);
                    selected++;
                }
                break;
            case BTN_PREV:
                if (page > 0) {
                    page--;
                }
                break;
            case BTN_NEXT:
                if (page < maxPage()) {
                    page++;
                }
                break;
            case BTN_DONE:
                Config.save();
                this.mc.displayGuiScreen(null);
                break;
            default:
                break;
        }
    }
}
