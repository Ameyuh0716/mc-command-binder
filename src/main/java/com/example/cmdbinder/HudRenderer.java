package com.example.cmdbinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/** 左下角 HUD：图标 / 备注 / [按键] 三列固定宽度，所有行严格对齐 */
public class HudRenderer {
    private static final int ICON = 16;
    private static final int PAD = 8;
    private static final int GAP = 6;
    private static final int MAX_W = 280;

    /** 当前可见的行（按列表顺序） */
    private static List<CommandBinding> rows(Minecraft mc) {
        List<CommandBinding> out = new ArrayList<CommandBinding>();
        for (CommandBinding b : Config.bindings) {
            if (b.showHud) {
                out.add(b);
            }
        }
        return out;
    }

    private static String labelOf(CommandBinding b) {
        if (b.label != null && !b.label.isEmpty()) {
            return b.label;
        }
        return b.command == null ? "" : b.command;
    }

    /** 计算所有行共用的标签列宽与按键列宽 */
    private static int[] columns(Minecraft mc, List<CommandBinding> list) {
        int labelW = 48;
        int keyW = 32;
        for (CommandBinding b : list) {
            labelW = Math.max(labelW, mc.fontRenderer.getStringWidth(labelOf(b)));
            keyW = Math.max(keyW, mc.fontRenderer.getStringWidth("[" + keyText(b.keyCode) + "]"));
        }
        labelW = Math.min(labelW, 160);
        keyW = Math.min(keyW, 64);
        int fixed = PAD * 2 + ICON + GAP * 2 + keyW;
        labelW = Math.max(24, Math.min(labelW, MAX_W - fixed));
        return new int[]{labelW, keyW};
    }

    /** 面板未缩放尺寸 */
    public static int[] panelSize(Minecraft mc) {
        List<CommandBinding> list = rows(mc);
        int[] c = columns(mc, list);
        int w = PAD * 2 + ICON + GAP * 2 + c[0] + c[1];
        int h = list.isEmpty() ? 0 : list.size() * Config.ROW_HEIGHT;
        return new int[]{w, h};
    }

    /** HUD 缩放后的像素尺寸 */
    public static int[] scaledPanelSize(Minecraft mc) {
        int[] size = panelSize(mc);
        float s = Config.hudScale;
        return new int[]{(int) Math.ceil(size[0] * s), (int) Math.ceil(size[1] * s)};
    }

    /** 解析 HUD 左上角坐标（GUI 缩放坐标系）。按相对比例定位，分辨率/窗口变化后保持相对位置 */
    public static int[] resolvePos(Minecraft mc, ScaledResolution sr) {
        int[] dim = scaledPanelSize(mc);
        int screenW = sr.getScaledWidth();
        int screenH = sr.getScaledHeight();
        Config.migrateLegacyPos(screenW, screenH, dim[0], dim[1]);

        int maxX = Math.max(0, screenW - dim[0]);
        int maxY = Math.max(0, screenH - dim[1]);
        int x;
        int y;
        if (Config.hudRelX >= 0.0D && Config.hudRelY >= 0.0D) {
            x = (int) Math.round(Config.clamp01(Config.hudRelX) * maxX);
            y = (int) Math.round(Config.clamp01(Config.hudRelY) * maxY);
        } else {
            x = 8;
            y = Math.max(0, screenH - dim[1] - 8);
        }
        x = Math.max(0, Math.min(x, maxX));
        y = Math.max(0, Math.min(y, maxY));
        return new int[]{x, y};
    }

    /** 绘制 HUD。x/y 为缩放后坐标；传入 -1/-1 表示自动解析 */
    public static void draw(Minecraft mc, ScaledResolution sr, int x, int y, float scale) {
        List<CommandBinding> list = rows(mc);
        if (list.isEmpty()) {
            return;
        }
        if (x < 0 || y < 0) {
            int[] p = resolvePos(mc, sr);
            x = p[0];
            y = p[1];
        }
        int[] size = panelSize(mc);
        int w = size[0];
        int[] c = columns(mc, list);
        int labelW = c[0];
        int keyW = c[1];
        int labelX = PAD + ICON + GAP;
        int keyX = w - PAD - keyW;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1.0F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

        for (int i = 0; i < list.size(); i++) {
            CommandBinding b = list.get(i);
            int ry = i * Config.ROW_HEIGHT;
            int alpha = b.enabled ? 0xAA : 0x55;
            drawRect(mc, 0, ry, w, Config.ROW_HEIGHT - 2, (alpha << 24) | 0x101018);
            int bar = b.enabled ? 0xFF44CC66 : 0xFF666666;
            drawRect(mc, 0, ry, 2, Config.ROW_HEIGHT - 2, bar);

            ItemStack stack = stackFor(b.iconItem);
            if (stack != null) {
                RenderHelper.enableGUIStandardItemLighting();
                GlStateManager.enableRescaleNormal();
                mc.getRenderItem().renderItemAndEffectIntoGUI(stack, PAD, ry + 2);
                GlStateManager.disableRescaleNormal();
                RenderHelper.disableStandardItemLighting();
            }

            int textColor = b.enabled ? 0xFFFFFFFF : 0xFF999999;
            mc.fontRenderer.drawString(fit(mc, labelOf(b), labelW), labelX, ry + 6, textColor, false);

            String key = "[" + keyText(b.keyCode) + "]";
            mc.fontRenderer.drawString(fit(mc, key, keyW), keyX, ry + 6,
                    b.enabled ? 0xFFFFD54F : 0xFF777777, false);
        }

        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    private static String fit(Minecraft mc, String s, int max) {
        if (s == null) {
            return "";
        }
        if (mc.fontRenderer.getStringWidth(s) <= max) {
            return s;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            sb.append(s.charAt(i));
            if (mc.fontRenderer.getStringWidth(sb.toString() + "...") > max) {
                sb.deleteCharAt(sb.length() - 1);
                break;
            }
        }
        return sb.toString() + "...";
    }

    public static String keyText(int keyCode) {
        if (keyCode <= 0) {
            return "未绑定";
        }
        String name = Keyboard.getKeyName(keyCode);
        return name == null || name.isEmpty() ? ("键码" + keyCode) : name;
    }

    /** 根据注册名解析物品；无效返回 null */
    public static ItemStack stackFor(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        try {
            ResourceLocation rl = new ResourceLocation(name.trim());
            Item item = Item.REGISTRY.getObject(rl);
            if (item == null) {
                return null;
            }
            return new ItemStack(item);
        } catch (Exception e) {
            return null;
        }
    }

    private static void drawRect(Minecraft mc, int x, int y, int w, int h, int color) {
        net.minecraft.client.gui.Gui.drawRect(x, y, x + w, y + h, color);
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        if (!Config.hudEnabled) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || mc.currentScreen != null) {
            return;
        }
        ScaledResolution sr = event.getResolution();
        draw(mc, sr, -1, -1, Config.hudScale);
    }

    /** 鼠标是否在 HUD 区域内（屏幕坐标 → 缩放坐标） */
    public static boolean isMouseOver(Minecraft mc, ScaledResolution sr) {
        if (!Config.hudEnabled || rows(mc).isEmpty()) {
            return false;
        }
        int[] mx = mouseScaled(mc, sr);
        int[] p = resolvePos(mc, sr);
        int[] size = panelSize(mc);
        float s = Config.hudScale;
        return mx[0] >= p[0] && mx[0] <= p[0] + size[0] * s
                && mx[1] >= p[1] && mx[1] <= p[1] + size[1] * s;
    }

    /** 屏幕像素坐标转 GUI 缩放坐标 */
    public static int[] mouseScaled(Minecraft mc, ScaledResolution sr) {
        int mx = Mouse.getX() * sr.getScaledWidth() / Math.max(1, mc.displayWidth);
        int my = (mc.displayHeight - Mouse.getY()) * sr.getScaledHeight() / Math.max(1, mc.displayHeight);
        return new int[]{mx, my};
    }

    private static boolean dragging = false;
    private static int dragOffX = 0;
    private static int dragOffY = 0;

    /** 游戏中按住 Ctrl 拖动 HUD；Ctrl + 滚轮缩放 */
    @SubscribeEvent
    public void onMouseInput(MouseEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || mc.currentScreen != null) {
            return;
        }
        ScaledResolution sr = new ScaledResolution(mc);
        boolean ctrl = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);

        if (!ctrl) {
            dragging = false;
            return;
        }

        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && isMouseOver(mc, sr)) {
            float s = Config.hudScale + (wheel > 0 ? 0.1F : -0.1F);
            Config.hudScale = Config.clampScale(s);
            Config.save();
            return;
        }

        int button = Mouse.getEventButton();
        if (button == 0) {
            if (Mouse.getEventButtonState() && isMouseOver(mc, sr)) {
                dragging = true;
                int[] m = mouseScaled(mc, sr);
                int[] p = resolvePos(mc, sr);
                dragOffX = m[0] - p[0];
                dragOffY = m[1] - p[1];
            } else if (!Mouse.getEventButtonState()) {
                if (dragging) {
                    Config.save();
                }
                dragging = false;
            }
        }

        if (dragging) {
            int[] m = mouseScaled(mc, sr);
            int[] dim = scaledPanelSize(mc);
            int x = m[0] - dragOffX;
            int y = m[1] - dragOffY;
            x = Math.max(0, Math.min(x, Math.max(0, sr.getScaledWidth() - dim[0])));
            y = Math.max(0, Math.min(y, Math.max(0, sr.getScaledHeight() - dim[1])));
            Config.setHudRelPos(x, y, sr.getScaledWidth(), sr.getScaledHeight(), dim[0], dim[1]);
        }
    }
}
