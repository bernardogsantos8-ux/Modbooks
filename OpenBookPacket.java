package com.example.custombook.network;

import com.example.custombook.book.BookData;
import com.example.custombook.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor → cliente: abre a tela do livro com o conteúdo completo. */
public record OpenBookPacket(BookData book) {

    public static void encode(OpenBookPacket msg, FriendlyByteBuf buf) {
        msg.book().write(buf);
    }

    public static OpenBookPacket decode(FriendlyByteBuf buf) {
        return new OpenBookPacket(BookData.read(buf));
    }

    public static void handle(OpenBookPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.openBook(msg.book())));
        ctx.get().setPacketHandled(true);
    }
}
