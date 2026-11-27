package com.example.cmdbinder.gui;

import net.minecraft.client.gui.Gui;

/** 所有 GUI 共用的像素级对齐规范：居中、等距、固定列宽。 */
public final class UiLayout {
    /** 统一面板宽度；内容区 = PANEL_W - 2 * PAD */
    public static final int PANEL_W = 460;
    public static final int PAD = 12;

    /** 标题 / 副标题 / 内容的垂直节奏（均为文字基线） */
    public static final int TITLE_Y = 14;
    public static final int TITLE_GAP = 16;
    public static final int CONTENT_GAP = 16;

    public static final int ROW_H = 22;
    public static final int BTN_H = 20;
    public static final int BTN_GAP = 8;

    private UiLayout() {
    }

    /** 整组精确居中：总宽为偶数时可做到左右零误差 */
    public static int centerX(int screenW, int totalW) {
        return (screenW - totalW) / 2;
    }

    /** 按给定宽度排一行按钮，返回每个按钮的 x（整组居中） */
    public static int[] rowX(int screenW, int... widths) {
        int total = -BTN_GAP;
        for (int w : widths) {
            total += w + BTN_GAP;
        }
        int[] xs = new int[widths.length];
        int cur = centerX(screenW, total);
        for (int i = 0; i < widths.length; i++) {
            xs[i] = cur;
            cur += widths[i] + BTN_GAP;
        }
        return xs;
    }

    /** 面板底色 + 四边 1px 描边 */
    public static void panel(int left, int top, int width, int height) {
        Gui.drawRect(left, top, left + width, top + height, 0xEE101018);
        Gui.drawRect(left, top, left + width, top + 1, 0xFFC9A227);
        Gui.drawRect(left, top + height - 1, left + width, top + height, 0xFF5A5A66);
        Gui.drawRect(left, top, left + 1, top + height, 0xFF5A5A66);
        Gui.drawRect(left + width - 1, top, left + width, top + height, 0xFF5A5A66);
    }

    /** 内容区分隔线 */
    public static void divider(int left, int width, int y) {
        Gui.drawRect(left, y, left + width, y + 1, 0x55FFFFFF);
    }
}
