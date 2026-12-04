package com.example.custombook.client;

import com.example.custombook.book.BookData;
import com.example.custombook.client.screen.CustomBookEditScreen;
import com.example.custombook.client.screen.CustomBookScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

/** Só é carregada no cliente (chamada via DistExecutor). */
public final class ClientPacketHandler {
    private ClientPacketHandler() {}

    public static void openBook(BookData book) {
        Minecraft.getInstance().setScreen(new CustomBookScreen(book));
    }

    public static void openEditor(InteractionHand hand, BookData book) {
        Minecraft.getInstance().setScreen(new CustomBookEditScreen(hand, book));
    }
}
