package com.example.custombook.network;

import com.example.custombook.book.BookData;
import com.example.custombook.book.BookStorage;
import com.example.custombook.item.CustomBookItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente → servidor: grava o livro editado no item que o jogador está segurando. */
public record SaveBookPacket(InteractionHand hand, BookData book) {

    public static void encode(SaveBookPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.hand());
        msg.book().write(buf);
    }

    public static SaveBookPacket decode(FriendlyByteBuf buf) {
        InteractionHand hand = buf.readEnum(InteractionHand.class);
        return new SaveBookPacket(hand, BookData.read(buf));
    }

    public static void handle(SaveBookPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player == null) return;
            ItemStack stack = player.getItemInHand(msg.hand());
            // Só aceita se o jogador realmente segura um livro editável
            if (!(stack.getItem() instanceof CustomBookItem) || !BookStorage.isEditable(stack)) return;
            BookStorage.write(stack, BookStorage.sanitize(msg.book()));
        });
        c.setPacketHandled(true);
    }
}
