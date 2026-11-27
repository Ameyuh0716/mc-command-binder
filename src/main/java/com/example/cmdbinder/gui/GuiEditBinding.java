package com.example.cmdbinder.gui;

import com.example.cmdbinder.CommandBinding;
import com.example.cmdbinder.Config;
import com.example.cmdbinder.HudRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;

import java.io.IOException;

/** 编辑绑定：460px 居中面板，标签与输入框固定 10px 间距，按钮行精确居中 */
public class GuiEditBinding extends GuiScreen {
    private static final int PANEL_H = 216;

    private static final int HINT_LABEL_Y = 40;
    private static final int FIELD_LABEL_Y = 50;
    private static final int HINT_CMD_Y = 86;
    private static final int FIELD_CMD_Y = 96;
    private static final int ROW1_Y = 132;
    private static final int ROW2_Y = 160;
    private static final int FOOTER_Y = 198;

    private final GuiScreen parent;
    private final int index;

    private GuiTextField labelField;
    private GuiTextField commandField;

    private boolean capturingKey = false;
    private int pendingKey;
    private boolean pendingEnabled;
    private boolean pendingShowHud;
    private String pendingIcon;

    private int panelLeft;
    private int panelTop;
    private int iconSlotX;

    private static final int BTN_KEY = 0;
    private static final int BTN_ENABLED = 1;
    private static final int BTN_SAVE = 2;
    private static final int BTN_CANCEL = 3;
    private static final int BTN_ICON = 4;
    private static final int BTN_HUD = 5;

    public GuiEditBinding(GuiScreen parent, int index) {
        this.parent = parent;
        this.index = index;
        CommandBinding b = Config.bindings.get(index);
        this.pendingKey = b.keyCode;
        this.pendingEnabled = b.enabled;
        this.pendingShowHud = b.showHud;
        this.pendingIcon = b.iconItem == null ? "" : b.iconItem;
    }

    @Override
    public void initGui() {
        panelLeft = UiLayout.centerX(this.width, UiLayout.PANEL_W);
        panelTop = Math.max(4, UiLayout.centerX(this.height, PANEL_H));

        int fieldW = UiLayout.PANEL_W - UiLayout.PAD * 2;
        labelField = new GuiTextField(0, this.fontRenderer,
                panelLeft + UiLayout.PAD, panelTop + FIELD_LABEL_Y, fieldW, 20);
        labelField.setMaxStringLength(64);
        labelField.setText(Config.bindings.get(index).label);

        commandField = new GuiTextField(1, this.fontRenderer,
                panelLeft + UiLayout.PAD, panelTop + FIELD_CMD_Y, fieldW, 20);
        commandField.setMaxStringLength(256);
        commandField.setText(Config.bindings.get(index).command);

        this.buttonList.clear();
        int[] r1 = UiLayout.rowX(this.width, 120, 100, 100);
        this.buttonList.add(new GuiButton(BTN_KEY, r1[0], panelTop + ROW1_Y, 120, UiLayout.BTN_H,
                "按键: " + GuiBinder.keyLabel(pendingKey)));
        this.buttonList.add(new GuiButton(BTN_ENABLED, r1[1], panelTop + ROW1_Y, 100, UiLayout.BTN_H,
                "状态: " + (pendingEnabled ? "启用" : "停用")));
        this.buttonList.add(new GuiButton(BTN_HUD, r1[2], panelTop + ROW1_Y, 100, UiLayout.BTN_H,
                "HUD: " + (pendingShowHud ? "显示" : "隐藏")));

        // [选择图标 220][图标槽 24][保存 84][取消 84]，间距 8，整组 436px
        int[] r2 = UiLayout.rowX(this.width, 220, 24, 84, 84);
        iconSlotX = r2[1];
        this.buttonList.add(new GuiButton(BTN_ICON, r2[0], panelTop + ROW2_Y, 220, UiLayout.BTN_H,
                "选择图标: " + iconLabel()));
        this.buttonList.add(new GuiButton(BTN_SAVE, r2[2], panelTop + ROW2_Y, 84, UiLayout.BTN_H, "保存"));
        this.buttonList.add(new GuiButton(BTN_CANCEL, r2[3], panelTop + ROW2_Y, 84, UiLayout.BTN_H, "取消"));

        labelField.setFocused(true);
    }

    private String iconLabel() {
        if (pendingIcon == null || pendingIcon.isEmpty()) {
            return "无";
        }
        String shortName = pendingIcon.contains(":")
                ? pendingIcon.substring(pendingIcon.indexOf(':') + 1) : pendingIcon;
        return shortName;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        UiLayout.panel(panelLeft, panelTop, UiLayout.PANEL_W, PANEL_H);

        drawCenteredString(this.fontRenderer, TextFormatting.GOLD + "编辑绑定 #" + (index + 1),
                this.width / 2, panelTop + UiLayout.TITLE_Y, 0xFFFFFF);
        drawString(this.fontRenderer, "备注名（HUD 上显示）",
                panelLeft + UiLayout.PAD, panelTop + HINT_LABEL_Y, 0xFFFFFF);
        labelField.drawTextBox();
        drawString(this.fontRenderer, "服务器指令（以 / 开头，例如 /home）",
                panelLeft + UiLayout.PAD, panelTop + HINT_CMD_Y, 0xFFFFFF);
        commandField.drawTextBox();

        // 图标槽：与按钮同行同高，24×20 的格子里居中放 16px 图标
        drawRect(iconSlotX, panelTop + ROW2_Y, iconSlotX + 24, panelTop + ROW2_Y + UiLayout.BTN_H, 0x44FFFFFF);
        ItemStack stack = HudRenderer.stackFor(pendingIcon);
        if (stack != null) {
            RenderHelper.enableGUIStandardItemLighting();
            GlStateManager.enableRescaleNormal();
            mc.getRenderItem().renderItemAndEffectIntoGUI(stack, iconSlotX + 4, panelTop + ROW2_Y + 2);
            GlStateManager.disableRescaleNormal();
            RenderHelper.disableStandardItemLighting();
        }

        if (capturingKey) {
            drawCenteredString(this.fontRenderer, TextFormatting.YELLOW + "请按下一个键（Esc 取消捕获）",
                    this.width / 2, panelTop + FOOTER_Y - 18, 0xFFFFFF);
        }
        drawCenteredString(this.fontRenderer, TextFormatting.GRAY + "同一键只触发第一个匹配且启用的绑定",
                this.width / 2, panelTop + FOOTER_Y, 0xFFFFFF);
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
            } else if (b.id == BTN_HUD) {
                b.displayString = "HUD: " + (pendingShowHud ? "显示" : "隐藏");
            } else if (b.id == BTN_ICON) {
                b.displayString = "选择图标: " + iconLabel();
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
            case BTN_HUD:
                pendingShowHud = !pendingShowHud;
                updateButtons();
                break;
            case BTN_ICON:
                this.mc.displayGuiScreen(new GuiItemSelector(this, new GuiItemSelector.IconCallback() {
                    @Override
                    public void onSelected(String registryName) {
                        pendingIcon = registryName == null ? "" : registryName;
                        updateButtons();
                    }
                }));
                break;
            case BTN_SAVE:
                CommandBinding b = Config.bindings.get(index);
                b.label = labelField.getText();
                b.command = commandField.getText();
                b.keyCode = pendingKey;
                b.enabled = pendingEnabled;
                b.showHud = pendingShowHud;
                b.iconItem = pendingIcon;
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
