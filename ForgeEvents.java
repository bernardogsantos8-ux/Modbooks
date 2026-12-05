package com.example.custombook;

import com.example.custombook.book.BookManager;
import com.example.custombook.command.CustomBookCommand;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Eventos do barramento Forge (servidor/comuns). */
@Mod.EventBusSubscriber(modid = CustomBookMod.MOD_ID)
public final class ForgeEvents {
    private ForgeEvents() {}

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        // Livros vêm do Data Pack: data/<namespace>/custombooks/*.json (recarrega com /reload)
        event.addListener(BookManager.INSTANCE);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CustomBookCommand.register(event.getDispatcher());
    }
}
