package com.example.cmdbinder.gui;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** 物品选择器：标题/搜索框/网格/页码/按钮全部沿屏幕中轴对齐 */
public class GuiItemSelector extends GuiScreen {
    private static final int COLS = 9;
    private static final int CELL = 36;
    private static final int GRID_W = COLS * CELL;
    private static final int GRID_TOP = 84;
    private static final int SEARCH_Y = 48;
    private static final int SEARCH_W = 360;
    private static final int FRAME_PAD = 4;

    private final GuiScreen parent;
    private final IconCallback callback;

    private GuiTextField searchField;
    private final List<ItemEntry> all = new ArrayList<ItemEntry>();
    private final List<ItemEntry> filtered = new ArrayList<ItemEntry>();
    private int scrollRow = 0;
    private String hoverName = null;

    private static final int BTN_DONE = 0;
    private static final int BTN_CLEAR = 1;

    public interface IconCallback {
        void onSelected(String registryName);
    }

    public GuiItemSelector(GuiScreen parent, IconCallback callback) {
        this.parent = parent;
        this.callback = callback;
        buildItems();
    }

    private void buildItems() {
        for (ResourceLocation rl : Item.REGISTRY.getKeys()) {
            Item item = Item.REGISTRY.getObject(rl);
            if (item == null) {
                continue;
            }
            String name = item.getItemStackDisplayName(new ItemStack(item));
            if (name == null || name.isEmpty() || "air".equals(rl.getResourcePath())) {
                continue;
            }
            all.add(new ItemEntry(rl.toString(), name, new ItemStack(item)));
        }
        Collections.sort(all, new Comparator<ItemEntry>() {
            @Override
            public int compare(ItemEntry a, ItemEntry b) {
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        applyFilter("");
    }

    private void applyFilter(String q) {
        filtered.clear();
        String needle = q == null ? "" : q.trim().toLowerCase();
        for (ItemEntry e : all) {
            if (needle.isEmpty() || e.name.toLowerCase().contains(needle)
                    || e.registryName.toLowerCase().contains(needle)) {
                filtered.add(e);
            }
        }
        scrollRow = 0;
    }

    private int gridLeft() {
        return UiLayout.centerX(this.width, GRID_W);
    }

    private int visibleRows() {
        int bottom = this.height - 64;
        return Math.max(1, (bottom - GRID_TOP) / CELL);
    }

    private int maxScroll() {
        return Math.max(0, (int) Math.ceil(filtered.size() / (double) COLS) - visibleRows());
    }

    @Override
    public void initGui() {
        int searchX = UiLayout.centerX(this.width, SEARCH_W);
        searchField = new GuiTextField(0, this.fontRenderer, searchX, SEARCH_Y, SEARCH_W, 20);
        searchField.setMaxStringLength(64);
        this.buttonList.clear();
        int[] bx = UiLayout.rowX(this.width, 100, 100);
        this.buttonList.add(new GuiButton(BTN_CLEAR, bx[0], this.height - 36, 100, UiLayout.BTN_H, "清除图标"));
        this.buttonList.add(new GuiButton(BTN_DONE, bx[1], this.height - 36, 100, UiLayout.BTN_H, "返回"));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        drawCenteredString(this.fontRenderer, TextFormatting.GOLD + "选择图标物品",
                this.width / 2, 14, 0xFFFFFF);
        drawCenteredString(this.fontRenderer, TextFormatting.GRAY + "输入名称搜索，点击物品作为图标",
                this.width / 2, 30, 0xFFFFFF);
        searchField.drawTextBox();

        int left = gridLeft();
        int frameH = visibleRows() * CELL + FRAME_PAD * 2;
        int frameX = left - FRAME_PAD;
        int frameY = GRID_TOP - FRAME_PAD;
        drawRect(frameX, frameY, frameX + GRID_W + FRAME_PAD * 2, frameY + frameH, 0xEE101018);
        drawRect(frameX, frameY, frameX + GRID_W + FRAME_PAD * 2, frameY + 1, 0xFFC9A227);
        drawRect(frameX, frameY + frameH - 1, frameX + GRID_W + FRAME_PAD * 2, frameY + frameH, 0xFF5A5A66);
        drawRect(frameX, frameY, frameX + 1, frameY + frameH, 0xFF5A5A66);
        drawRect(frameX + GRID_W + FRAME_PAD * 2 - 1, frameY, frameX + GRID_W + FRAME_PAD * 2, frameY + frameH, 0xFF5A5A66);

        hoverName = null;
        RenderHelper.enableGUIStandardItemLighting();
        for (int row = 0; row < visibleRows(); row++) {
            int dataRow = scrollRow + row;
            for (int col = 0; col < COLS; col++) {
                int index = dataRow * COLS + col;
                if (index >= filtered.size()) {
                    break;
                }
                int x = left + col * CELL;
                int y = GRID_TOP + row * CELL;
                boolean hovered = mouseX >= x && mouseX < x + CELL - 2
                        && mouseY >= y && mouseY < y + CELL - 2;

                drawRect(x, y, x + CELL - 2, y + CELL - 2, hovered ? 0x66999999 : 0x44555555);
                if (hovered) {
                    drawRect(x, y, x + CELL - 2, y + 1, 0xFFFFD700);
                    drawRect(x, y + CELL - 3, x + CELL - 2, y + CELL - 2, 0xFFFFD700);
                    drawRect(x, y, x + 1, y + CELL - 2, 0xFFFFD700);
                    drawRect(x + CELL - 3, y, x + CELL - 2, y + CELL - 2, 0xFFFFD700);
                    hoverName = filtered.get(index).name;
                }
                ItemStack stack = filtered.get(index).stack;
                mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x + 10, y + 8);
            }
        }
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();

        drawCenteredString(this.fontRenderer, "第 " + (scrollRow + 1) + " / " + (maxScroll() + 1)
                        + " 行 · 共 " + filtered.size() + " 个物品",
                this.width / 2, this.height - 56, 0xFFFFFF);

        if (hoverName != null) {
            List<String> tip = new ArrayList<String>();
            tip.add(hoverName);
            this.drawHoveringText(tip, mouseX, mouseY);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        searchField.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) {
            return;
        }
        int left = gridLeft();
        int right = left + GRID_W;
        int bottom = GRID_TOP + visibleRows() * CELL;
        // 严格矩形判定，避免整数除法向零截断误选
        if (mouseX < left || mouseX >= right || mouseY < GRID_TOP || mouseY >= bottom) {
            return;
        }
        int col = (mouseX - left) / CELL;
        int row = (mouseY - GRID_TOP) / CELL;
        if (col < 0 || col >= COLS || row < 0 || row >= visibleRows()) {
            return;
        }
        int index = (scrollRow + row) * COLS + col;
        if (index >= 0 && index < filtered.size()) {
            callback.onSelected(filtered.get(index).registryName);
            this.mc.displayGuiScreen(parent);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }
        if (wheel > 0) {
            scrollRow = Math.max(0, scrollRow - 1);
        } else {
            scrollRow = Math.min(maxScroll(), scrollRow + 1);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        String before = searchField.getText();
        searchField.textboxKeyTyped(typedChar, keyCode);
        if (!before.equals(searchField.getText())) {
            applyFilter(searchField.getText());
        }
        if (keyCode == org.lwjgl.input.Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(parent);
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == BTN_DONE) {
            this.mc.displayGuiScreen(parent);
        } else if (button.id == BTN_CLEAR) {
            callback.onSelected("");
            this.mc.displayGuiScreen(parent);
        }
    }

    private static class ItemEntry {
        final String registryName;
        final String name;
        final ItemStack stack;

        ItemEntry(String registryName, String name, ItemStack stack) {
            this.registryName = registryName;
            this.name = name;
            this.stack = stack;
        }
    }
}
