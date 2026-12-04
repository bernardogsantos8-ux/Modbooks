package com.example.custombook.item;

import com.example.custombook.book.BookData;
import com.example.custombook.book.BookManager;
import com.example.custombook.network.BookNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CustomBookItem extends Item {
    public static final String NBT_BOOK_ID = "BookId";
    public static final String NBT_COVER = "CoverColor";

    public CustomBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            CompoundTag tag = stack.getTag();
            String id = tag != null ? tag.getString(NBT_BOOK_ID) : "";
            BookData book = BookManager.INSTANCE.get(id);
            if (book == null) {
                serverPlayer.displayClientMessage(
                        Component.literal("Livro não encontrado: " + id).withStyle(ChatFormatting.RED), true);
            } else {
                BookNetworking.sendOpen(serverPlayer, book);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
