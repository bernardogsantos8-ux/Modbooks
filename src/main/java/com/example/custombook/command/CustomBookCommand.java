package com.example.custombook.command;

import com.example.custombook.CustomBookMod;
import com.example.custombook.book.BookData;
import com.example.custombook.book.BookManager;
import com.example.custombook.book.BookStorage;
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
                // /custombook give <jogador> <id>  → livro fixo vindo de um Data Pack
                .then(Commands.literal("give")
                        .then(Commands.argument("jogador", EntityArgument.player())
                                .then(Commands.argument("id_do_livro", StringArgumentType.word())
                                        .suggests((ctx, builder) ->
                                                SharedSuggestionProvider.suggest(BookManager.INSTANCE.ids(), builder))
                                        .executes(ctx -> give(
                                                ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "jogador"),
                                                StringArgumentType.getString(ctx, "id_do_livro"))))))
                // /custombook new [jogador]  → livro em branco, editável dentro do jogo
                .then(Commands.literal("new")
                        .executes(ctx -> giveBlank(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("jogador", EntityArgument.player())
                                .executes(ctx -> giveBlank(ctx.getSource(), EntityArgument.getPlayer(ctx, "jogador"))))));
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

        hand(target, stack);
        source.sendSuccess(() -> Component.literal("Livro \"" + book.title() + "\" entregue a "
                + target.getName().getString()), true);
        return 1;
    }

    private static int giveBlank(CommandSourceStack source, ServerPlayer target) {
        hand(target, BookStorage.createBlank());
        source.sendSuccess(() -> Component.literal("Livro em branco entregue a "
                + target.getName().getString() + ". Shift + botão direito para editar."), true);
        return 1;
    }

    private static void hand(ServerPlayer target, ItemStack stack) {
        if (!target.getInventory().add(stack)) {
            target.drop(stack, false);
        }
    }
}
