package com.example.custombook.network;

import com.example.custombook.CustomBookMod;
import com.example.custombook.book.BookData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class BookNetworking {
    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CustomBookMod.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private BookNetworking() {}

    public static void register() {
        CHANNEL.registerMessage(0, OpenBookPacket.class,
                OpenBookPacket::encode, OpenBookPacket::decode, OpenBookPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendOpen(ServerPlayer player, BookData book) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenBookPacket(book));
    }
}
