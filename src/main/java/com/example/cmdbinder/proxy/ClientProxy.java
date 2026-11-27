package com.example.cmdbinder.proxy;

import com.example.cmdbinder.CommandBinding;
import com.example.cmdbinder.Config;
import com.example.cmdbinder.HudRenderer;
import com.example.cmdbinder.gui.GuiBinder;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

import java.util.HashMap;
import java.util.Map;

@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {
    private boolean prevConfigDown = false;
    private final Map<Integer, Boolean> prevBind = new HashMap<Integer, Boolean>();

    @Override
    public void init() {
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new HudRenderer());
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        boolean inGame = mc.world != null && mc.player != null && mc.currentScreen == null;

        // ---- 打开配置界面 ----
        int ck = Config.configKey;
        boolean configDown = ck > 0 && Keyboard.isKeyDown(ck);
        boolean openGui = inGame && configDown && !prevConfigDown;
        prevConfigDown = configDown;

        // ---- 指令按键：检测上升沿，按住不会连发 ----
        boolean allowSend = inGame && !openGui;
        for (CommandBinding b : Config.bindings) {
            int k = b.keyCode;
            boolean down = k > 0 && Keyboard.isKeyDown(k);
            boolean was = Boolean.TRUE.equals(prevBind.get(k));
            prevBind.put(k, down);
            if (allowSend && down && !was) {
                String cmd = Config.commandForKey(k);
                if (cmd != null) {
                    mc.player.sendChatMessage(cmd);
                }
            }
        }

        if (openGui) {
            mc.displayGuiScreen(new GuiBinder());
        }
    }
}
