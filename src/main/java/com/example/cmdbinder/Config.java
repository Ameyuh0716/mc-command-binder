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
    /** HUD 相对屏幕左上角的坐标（GUI 缩放坐标系），-1 表示尚未设置，用默认左下角 */
    public static int hudX = -1;
    public static int hudY = -1;
    /** HUD 缩放比例，范围 0.5~2.0 */
    public static float hudScale = 1.0F;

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
                if (h.hudX != null) {
                    hudX = h.hudX;
                }
                if (h.hudY != null) {
                    hudY = h.hudY;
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
            h.hudX = hudX;
            h.hudY = hudY;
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
        Float hudScale;
        List<CommandBinding> bindings;
    }
}
