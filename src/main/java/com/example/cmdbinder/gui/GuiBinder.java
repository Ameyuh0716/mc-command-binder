package com.example.cmdbinder.gui;

import com.example.cmdbinder.CommandBinding;
import com.example.cmdbinder.Config;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.List;

public class GuiBinder extends GuiScreen {
    private static final int ROWS_PER_PAGE = 8;

    private static final int BTN_ADD = 0;
    private static final int BTN_EDIT = 1;
    private static final int BTN_DELETE = 2;
    private static final int BTN_TOGGLE = 3;
    private static final int BTN_CONFIG_KEY = 4;
    private static final int BTN_DONE = 5;
    private static final int BTN_PREV = 6;
    private static final int BTN_NEXT = 7;

    private int page = 0;
    private int selected = -1;
    private boolean capturingConfigKey = false;

    private int guiLeft;
    private int guiTop;
    private int rowTop;

    @Override
    public void initGui() {
        int w = 440;
        int contentHeight = 250;
        guiLeft = (this.width - w) / 2;
        guiTop = Math.max(4, (this.height - contentHeight) / 2);
        rowTop = guiTop + 46;

        this.buttonList.clear();
        int navY = rowTop + ROWS_PER_PAGE * 22;
        int bottom = navY + 26;

        this.buttonList.add(new GuiButton(BTN_ADD, guiLeft + 8, bottom, 62, 20, "添加"));
        this.buttonList.add(new GuiButton(BTN_EDIT, guiLeft + 74, bottom, 62, 20, "编辑"));
        this.buttonList.add(new GuiButton(BTN_DELETE, guiLeft + 140, bottom, 62, 20, "删除"));
        this.buttonList.add(new GuiButton(BTN_TOGGLE, guiLeft + 206, bottom, 62, 20, "启用/停用"));
        this.buttonList.add(new GuiButton(BTN_CONFIG_KEY, guiLeft + 272, bottom, 96, 20, "配置键..."));
        this.buttonList.add(new GuiButton(BTN_DONE, guiLeft + 372, bottom, 60, 20, "完成"));

        this.buttonList.add(new GuiButton(BTN_PREV, guiLeft + 8, navY, 50, 18, "上一页"));
        this.buttonList.add(new GuiButton(BTN_NEXT, guiLeft + w - 58, navY, 50, 18, "下一页"));
    }

    private int maxPage() {
        return Math.max(0, (Config.bindings.size() - 1) / ROWS_PER_PAGE);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        drawCenteredString(this.fontRenderer, TextFormatting.GOLD + "Command Binder · 指令绑定", this.width / 2, guiTop, 0xFFFFFF);
        drawCenteredString(this.fontRenderer, TextFormatting.GRAY + "选中一行后可编辑/删除；按绑定的键即可发送指令", this.width / 2, guiTop + 14, 0xFFFFFF);

        String keyName = keyLabel(Config.configKey);
        drawString(this.fontRenderer, "打开配置界面: " + (capturingConfigKey
                ? TextFormatting.YELLOW + "请按一个键..."
                : TextFormatting.AQUA + keyName), guiLeft + 8, guiTop + 30, 0xFFFFFF);

        List<CommandBinding> list = Config.bindings;
        int start = page * ROWS_PER_PAGE;
        for (int i = 0; i < ROWS_PER_PAGE; i++) {
            int index = start + i;
            int y = rowTop + i * 22;

            drawRect(guiLeft + 4, y - 2, guiLeft + 436, y + 18, 0x44FFFFFF);
            if (index == selected) {
                drawRect(guiLeft + 4, y - 2, guiLeft + 436, y + 18, 0x668888FF);
            }

            if (index >= list.size()) {
                continue;
            }
            CommandBinding b = list.get(index);
            String status = b.enabled ? TextFormatting.GREEN + "●" : TextFormatting.RED + "●";
            String line = status + " " + TextFormatting.YELLOW + keyLabel(b.keyCode)
                    + TextFormatting.WHITE + "  " + (b.label == null ? "" : b.label)
                    + "  " + TextFormatting.GRAY + trim(b.command, 26);
            drawString(this.fontRenderer, line, guiLeft + 10, y + 2, 0xFFFFFF);
        }

        drawCenteredString(this.fontRenderer, "第 " + (page + 1) + " / " + (maxPage() + 1) + " 页", this.width / 2, rowTop + ROWS_PER_PAGE * 22 + 4, 0xFFFFFF);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private static String trim(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "...";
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
            int y = rowTop + i * 22;
            if (mouseX >= guiLeft + 4 && mouseX <= guiLeft + 436 && mouseY >= y - 2 && mouseY <= y + 18) {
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
