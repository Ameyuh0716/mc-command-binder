package com.example.cmdbinder;

/**
 * 一条「按键 → 服务器指令」绑定。
 */
public class CommandBinding {
    /** LWJGL 键码，0 表示未绑定 */
    public int keyCode = 0;
    /** 要发送的指令，例如 /home */
    public String command = "";
    /** 备注名，仅用于 GUI 显示 */
    public String label = "";
    /** 是否启用 */
    public boolean enabled = true;

    public CommandBinding() {
    }

    public CommandBinding(int keyCode, String command, String label, boolean enabled) {
        this.keyCode = keyCode;
        this.command = command;
        this.label = label;
        this.enabled = enabled;
    }
}
