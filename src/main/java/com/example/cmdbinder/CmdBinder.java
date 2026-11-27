package com.example.cmdbinder;

import com.example.cmdbinder.proxy.CommonProxy;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = CmdBinder.MODID, name = CmdBinder.NAME, version = CmdBinder.VERSION,
     acceptedMinecraftVersions = "[1.12.2]", clientSideOnly = true)
public class CmdBinder {
    public static final String MODID = "cmdbinder";
    public static final String NAME = "Command Binder";
    public static final String VERSION = "1.0.0";

    @Mod.Instance(MODID)
    public static CmdBinder instance;

    @SidedProxy(clientSide = "com.example.cmdbinder.proxy.ClientProxy",
                serverSide = "com.example.cmdbinder.proxy.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Config.init(event.getSuggestedConfigurationFile());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init();
    }
}
