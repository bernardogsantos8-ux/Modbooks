package com.example.custombook.network;

import com.example.custombook.book.BookData;
import com.example.custombook.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor → cliente: abre o editor com o conteúdo atual do livro. */
public record OpenEditorPacket(InteractionHand hand, BookData book) {

    public static void encode(OpenEditorPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.hand());
        msg.book().write(buf);
    }

    public static OpenEditorPacket decode(FriendlyByteBuf buf) {
        InteractionHand hand = buf.readEnum(InteractionHand.class);
        return new OpenEditorPacket(hand, BookData.read(buf));
    }

    public static void handle(OpenEditorPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.openEditor(msg.hand(), msg.book())));
        ctx.get().setPacketHandled(true);
    }
}
