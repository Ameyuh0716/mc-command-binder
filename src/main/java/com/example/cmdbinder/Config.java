package com.example.cmdbinder;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Config {
    public static final Logger LOG = LogManager.getLogger("cmdbinder");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MAX_SLOTS = 48;

    private static File file;
    public static final List<CommandBinding> bindings = new ArrayList<CommandBinding>();

    /** 打开配置界面的按键（LWJGL 键码，默认 0 = 未绑定） */
    public static int configKey = 0;

    // ---- HUD 显示配置 ----
    /** 是否显示 HUD 组件 */
    public static boolean hudEnabled = true;
    /** 旧版绝对像素坐标，仅用于迁移，新版不再写入 */
    private static int hudX = -1;
    private static int hudY = -1;
    /** 新版位置：HUD 左上角在可用区域内的比例（0~1），-1 表示尚未设置，用默认左下角 */
    public static double hudRelX = -1.0D;
    public static double hudRelY = -1.0D;
    /** HUD 缩放比例，范围 0.5~2.0 */
    public static float hudScale = 1.0F;

    private static boolean legacyPos = false;

    /** 默认行高（未缩放） */
    public static final int ROW_HEIGHT = 22;

    public static void init(File suggestedConfigFile) {
        File dir = suggestedConfigFile.getParentFile();
        if (dir == null) {
            dir = new File("config");
        }
        if (!dir.exists()) {
            dir.mkdirs();
        }
        file = new File(dir, "cmdbinder.json");
        load();
        // 默认用 K 键打开配置界面（LWJGL KEY_K = 37）
        if (configKey <= 0) {
            configKey = 37;
        }
        // HUD 缩放钳制
        hudScale = clampScale(hudScale);
        save();
    }

    public static void load() {
        bindings.clear();
        configKey = 0;
        hudEnabled = true;
        hudX = -1;
        hudY = -1;
        hudRelX = -1.0D;
        hudRelY = -1.0D;
        legacyPos = false;
        hudScale = 1.0F;
        if (file == null || !file.exists()) {
            // 默认给几条示例，方便用户看到格式
            bindings.add(new CommandBinding(0, "/home", "回家", true));
            bindings.add(new CommandBinding(0, "/sethome", "设置家", true));
            bindings.add(new CommandBinding(0, "/back", "返回", true));
            return;
        }
        try (FileReader r = new FileReader(file)) {
            Holder h = GSON.fromJson(r, Holder.class);
            if (h != null) {
                if (h.configKey > 0) {
                    configKey = h.configKey;
                }
                if (h.hudEnabled != null) {
                    hudEnabled = h.hudEnabled;
                }
                if (h.hudRelX != null) {
                    hudRelX = clamp01(h.hudRelX);
                }
                if (h.hudRelY != null) {
                    hudRelY = clamp01(h.hudRelY);
                }
                if (h.hudX != null) {
                    hudX = h.hudX;
                }
                if (h.hudY != null) {
                    hudY = h.hudY;
                }
                if ((h.hudRelX == null || h.hudRelY == null)
                        && ((h.hudX != null && h.hudX >= 0) || (h.hudY != null && h.hudY >= 0))) {
                    legacyPos = true;
                }
                if (h.hudScale != null) {
                    hudScale = h.hudScale;
                }
                if (h.bindings != null) {
                    for (CommandBinding b : h.bindings) {
                        if (b != null) {
                            bindings.add(b);
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOG.error("Failed to load cmdbinder config", e);
        }
    }

    public static void save() {
        if (file == null) {
            return;
        }
        try {
            Holder h = new Holder();
            h.configKey = configKey;
            h.hudEnabled = hudEnabled;
            h.hudX = -1;
            h.hudY = -1;
            h.hudRelX = hudRelX;
            h.hudRelY = hudRelY;
            h.hudScale = hudScale;
            h.bindings = new ArrayList<CommandBinding>(bindings);
            try (FileWriter w = new FileWriter(file)) {
                GSON.toJson(h, w);
            }
        } catch (IOException e) {
            LOG.error("Failed to save cmdbinder config", e);
        }
    }

    public static boolean canAdd() {
        return bindings.size() < MAX_SLOTS;
    }

    /** 消费按键事件：找到绑定到该键且启用的指令；返回是否发送成功 */
    public static String commandForKey(int keyCode) {
        if (keyCode <= 0) {
            return null;
        }
        // 配置界面按键不触发指令
        if (keyCode == configKey) {
            return null;
        }
        for (CommandBinding b : bindings) {
            if (b.enabled && b.keyCode == keyCode && b.command != null && !b.command.trim().isEmpty()) {
                return b.command;
            }
        }
        return null;
    }

    /** 上移/下移，用于调整 HUD 展示顺序 */
    public static void move(int index, int dir) {
        int j = index + dir;
        if (index < 0 || j < 0 || index >= bindings.size() || j >= bindings.size()) {
            return;
        }
        Collections.swap(bindings, index, j);
        save();
    }

    public static double clamp01(double v) {
        if (Double.isNaN(v)) {
            return 0.0D;
        }
        return v < 0.0D ? 0.0D : (v > 1.0D ? 1.0D : v);
    }

    /** 按当前屏幕与面板尺寸，把绝对左上角坐标写入相对比例 */
    public static void setHudRelPos(int x, int y, int screenW, int screenH, int panelW, int panelH) {
        int maxX = Math.max(1, screenW - panelW);
        int maxY = Math.max(1, screenH - panelH);
        hudRelX = clamp01(x / (double) maxX);
        hudRelY = clamp01(y / (double) maxY);
        hudX = -1;
        hudY = -1;
        legacyPos = false;
    }

    /** 把旧版绝对坐标配置迁移成相对比例；仅在首次能拿到屏幕尺寸时执行 */
    public static void migrateLegacyPos(int screenW, int screenH, int panelW, int panelH) {
        if (!legacyPos) {
            return;
        }
        if (hudX >= 0) {
            int maxX = Math.max(1, screenW - panelW);
            hudRelX = clamp01(hudX / (double) maxX);
        }
        if (hudY >= 0) {
            int maxY = Math.max(1, screenH - panelH);
            hudRelY = clamp01(hudY / (double) maxY);
        }
        hudX = -1;
        hudY = -1;
        legacyPos = false;
        save();
    }

    public static void resetHudPos() {
        hudX = -1;
        hudY = -1;
        hudRelX = -1.0D;
        hudRelY = -1.0D;
        legacyPos = false;
    }

    public static float clampScale(float s) {
        if (Float.isNaN(s) || s < 0.5F) {
            return 0.5F;
        }
        if (s > 2.0F) {
            return 2.0F;
        }
        return s;
    }

    private static class Holder {
        Integer configKey;
        Boolean hudEnabled;
        Integer hudX;
        Integer hudY;
        Double hudRelX;
        Double hudRelY;
        Float hudScale;
        List<CommandBinding> bindings;
    }
}
