package com.example.cmdbinder.gui;

import com.example.cmdbinder.CommandBinding;
import com.example.cmdbinder.Config;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;

import java.io.IOException;

public class GuiEditBinding extends GuiScreen {
    private final GuiScreen parent;
    private final int index;

    private GuiTextField labelField;
    private GuiTextField commandField;

    private boolean capturingKey = false;
    private int pendingKey;
    private boolean pendingEnabled;

    private static final int BTN_KEY = 0;
    private static final int BTN_ENABLED = 1;
    private static final int BTN_SAVE = 2;
    private static final int BTN_CANCEL = 3;

    public GuiEditBinding(GuiScreen parent, int index) {
        this.parent = parent;
        this.index = index;
        CommandBinding b = Config.bindings.get(index);
        this.pendingKey = b.keyCode;
        this.pendingEnabled = b.enabled;
    }

    @Override
    public void initGui() {
        int w = 420;
        int left = (this.width - w) / 2;

        labelField = new GuiTextField(0, this.fontRenderer, left + 20, 58, w - 40, 20);
        labelField.setMaxStringLength(64);
        labelField.setText(Config.bindings.get(index).label);

        commandField = new GuiTextField(1, this.fontRenderer, left + 20, 108, w - 40, 20);
        commandField.setMaxStringLength(256);
        commandField.setText(Config.bindings.get(index).command);

        this.buttonList.clear();
        this.buttonList.add(new GuiButton(BTN_KEY, left + 20, 144, 120, 20, "按键: " + GuiBinder.keyLabel(pendingKey)));
        this.buttonList.add(new GuiButton(BTN_ENABLED, left + 146, 144, 100, 20,
                "状态: " + (pendingEnabled ? "启用" : "停用")));
        this.buttonList.add(new GuiButton(BTN_SAVE, left + 252, 144, 70, 20, "保存"));
        this.buttonList.add(new GuiButton(BTN_CANCEL, left + 328, 144, 70, 20, "取消"));

        labelField.setFocused(true);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int left = (this.width - 420) / 2;
        drawCenteredString(this.fontRenderer, TextFormatting.GOLD + "编辑绑定 #" + (index + 1), this.width / 2, 16, 0xFFFFFF);
        drawString(this.fontRenderer, "备注名（仅用于显示）", left + 20, 44, 0xFFFFFF);
        labelField.drawTextBox();
        drawString(this.fontRenderer, "服务器指令（以 / 开头，例如 /home）", left + 20, 94, 0xFFFFFF);
        commandField.drawTextBox();
        if (capturingKey) {
            drawCenteredString(this.fontRenderer, TextFormatting.YELLOW + "请按下一个键（Esc 取消捕获）", this.width / 2, 180, 0xFFFFFF);
        }
        drawCenteredString(this.fontRenderer, TextFormatting.GRAY + "提示：同一个键只会触发第一个匹配且启用的绑定", this.width / 2, 200, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        labelField.mouseClicked(mouseX, mouseY, mouseButton);
        commandField.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (capturingKey) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                capturingKey = false;
            } else {
                pendingKey = keyCode;
                capturingKey = false;
                updateButtons();
            }
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(parent);
            return;
        }
        labelField.textboxKeyTyped(typedChar, keyCode);
        commandField.textboxKeyTyped(typedChar, keyCode);
    }

    private void updateButtons() {
        for (GuiButton b : this.buttonList) {
            if (b.id == BTN_KEY) {
                b.displayString = "按键: " + GuiBinder.keyLabel(pendingKey);
            } else if (b.id == BTN_ENABLED) {
                b.displayString = "状态: " + (pendingEnabled ? "启用" : "停用");
            }
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case BTN_KEY:
                capturingKey = true;
                break;
            case BTN_ENABLED:
                pendingEnabled = !pendingEnabled;
                updateButtons();
                break;
            case BTN_SAVE:
                CommandBinding b = Config.bindings.get(index);
                b.label = labelField.getText();
                b.command = commandField.getText();
                b.keyCode = pendingKey;
                b.enabled = pendingEnabled;
                Config.save();
                this.mc.displayGuiScreen(parent);
                break;
            case BTN_CANCEL:
                this.mc.displayGuiScreen(parent);
                break;
            default:
                break;
        }
    }
}
