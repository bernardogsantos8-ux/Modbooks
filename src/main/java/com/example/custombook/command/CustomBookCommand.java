package com.example.custombook.command;

import com.example.custombook.CustomBookMod;
import com.example.custombook.book.BookData;
import com.example.custombook.book.BookManager;
import com.example.custombook.item.CustomBookItem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class CustomBookCommand {
    private CustomBookCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("custombook")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("give")
                        .then(Commands.argument("jogador", EntityArgument.player())
                                .then(Commands.argument("id_do_livro", StringArgumentType.word())
                                        .suggests((ctx, builder) ->
                                                SharedSuggestionProvider.suggest(BookManager.INSTANCE.ids(), builder))
                                        .executes(ctx -> give(
                                                ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "jogador"),
                                                StringArgumentType.getString(ctx, "id_do_livro")))))));
    }

    private static int give(CommandSourceStack source, ServerPlayer target, String bookId) throws CommandSyntaxException {
        BookData book = BookManager.INSTANCE.get(bookId);
        if (book == null) {
            source.sendFailure(Component.literal("Livro desconhecido: " + bookId));
            return 0;
        }

        ItemStack stack = new ItemStack(CustomBookMod.CUSTOM_BOOK.get());
        stack.getOrCreateTag().putString(CustomBookItem.NBT_BOOK_ID, book.id());
        stack.getOrCreateTag().putInt(CustomBookItem.NBT_COVER, book.coverColor());
        stack.setHoverName(Component.literal(book.title())
                .withStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GOLD)));

        if (!target.getInventory().add(stack)) {
            target.drop(stack, false);
        }
        source.sendSuccess(() -> Component.literal("Livro \"" + book.title() + "\" entregue a "
                + target.getName().getString()), true);
        return 1;
    }
}
