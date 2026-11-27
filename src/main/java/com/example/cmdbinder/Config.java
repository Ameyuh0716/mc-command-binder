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
import java.util.List;

public final class Config {
    public static final Logger LOG = LogManager.getLogger("cmdbinder");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MAX_SLOTS = 48;

    private static File file;
    public static final List<CommandBinding> bindings = new ArrayList<CommandBinding>();

    /** 打开配置界面的按键（LWJGL 键码，默认 0 = 未绑定） */
    public static int configKey = 0;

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
            save();
        }
    }

    public static void load() {
        bindings.clear();
        configKey = 0;
        if (file == null || !file.exists()) {
            // 默认给几条示例，方便用户看到格式
            bindings.add(new CommandBinding(0, "/home", "回家", true));
            bindings.add(new CommandBinding(0, "/sethome", "设置家", true));
            bindings.add(new CommandBinding(0, "/back", "返回", true));
            save();
            return;
        }
        try (FileReader r = new FileReader(file)) {
            Holder h = GSON.fromJson(r, Holder.class);
            if (h != null) {
                if (h.configKey > 0) {
                    configKey = h.configKey;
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

    private static class Holder {
        int configKey;
        List<CommandBinding> bindings;
    }
}
