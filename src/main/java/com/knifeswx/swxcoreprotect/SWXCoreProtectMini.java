package com.knifeswx.swxcoreprotect;

import com.knifeswx.swxcoreprotect.commands.InspectCommand;
import com.knifeswx.swxcoreprotect.commands.NearCommand;
import com.knifeswx.swxcoreprotect.config.ModConfig;
import com.knifeswx.swxcoreprotect.data.DataManager;
import com.knifeswx.swxcoreprotect.data.DatabaseManager;
import com.knifeswx.swxcoreprotect.events.BlockEventHandler;
import com.knifeswx.swxcoreprotect.events.ContainerEventHandler;
import com.knifeswx.swxcoreprotect.events.PlayerEventHandler;
import com.knifeswx.swxcoreprotect.events.InventoryEventHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(SWXCoreProtectMini.MODID)
public class SWXCoreProtectMini {
    public static final String MODID = "swxcoreprotect_mini";
    public static final Logger LOGGER = LogManager.getLogger();

    private static DataManager dataManager;
    private static DatabaseManager databaseManager;

    public SWXCoreProtectMini() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::commonSetup);
        ModLoadingContext.get().registerConfig(Type.COMMON, ModConfig.SPEC);

        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new BlockEventHandler());
        MinecraftForge.EVENT_BUS.register(new ContainerEventHandler());
        MinecraftForge.EVENT_BUS.register(new PlayerEventHandler());
        MinecraftForge.EVENT_BUS.register(new InventoryEventHandler());
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        dataManager = new DataManager();
        databaseManager = new DatabaseManager();
    }

    public static DataManager getDataManager() {
        return dataManager;
    }

    public static DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        InspectCommand.register(event.getDispatcher());
        NearCommand.register(event.getDispatcher());
    }
}
