package com.example.custombook.client;

import com.example.custombook.book.BookData;
import com.example.custombook.client.screen.CustomBookScreen;
import net.minecraft.client.Minecraft;

/** Só é carregada no cliente (chamada via DistExecutor). */
public final class ClientPacketHandler {
    private ClientPacketHandler() {}

    public static void openBook(BookData book) {
        Minecraft.getInstance().setScreen(new CustomBookScreen(book));
    }
}
