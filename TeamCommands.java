package com.aquateams;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.command.Commands;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.ServerScoreboard;
import net.minecraft.util.text.ChatFormatting;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class TeamCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<net.minecraft.command.CommandSource> d = event.getDispatcher();

        d.register(Commands.literal("tteam")
            .then(Commands.literal("create")
                .then(Commands.argument("name", StringArgumentType.word())
                    .then(Commands.argument("color", StringArgumentType.word())
                        .executes(ctx -> create(ctx.getSource().getPlayerOrException(),
                            StringArgumentType.getString(ctx, "name"),
                            StringArgumentType.getString(ctx, "color"))))))
            .then(Commands.literal("join")
                .then(Commands.argument("name", StringArgumentType.word())
                    .executes(ctx -> join(ctx.getSource().getPlayerOrException(),
                        StringArgumentType.getString(ctx, "name")))))
            .then(Commands.literal("leave").executes(ctx -> leave(ctx.getSource().getPlayerOrException())))
            .then(Commands.literal("remove")
                .then(Commands.argument("player", StringArgumentType.word())
                    .executes(ctx -> remove(ctx.getSource().getPlayerOrException(),
                        StringArgumentType.getString(ctx, "player")))))
            .then(Commands.literal("chat").executes(ctx -> toggleChat(ctx.getSource().getPlayerOrException())))
        );

        d.register(Commands.literal("tglow").then(Commands.literal("team")
            .executes(ctx -> toggleGlow(ctx.getSource().getPlayerOrException()))));

        d.register(Commands.literal("tpvp").then(Commands.literal("team")
            .executes(ctx -> togglePvp(ctx.getSource().getPlayerOrException()))));
    }

    private static int create(ServerPlayerEntity p, String name, String colorName) {
        ServerScoreboard board = p.getLevel().getScoreboard();
        if (board.getPlayerTeam(name) != null) return fail(p, "این تیم از قبل وجود دارد.");
        ChatFormatting color = parseColor(colorName);
        if (color == null) return fail(p, "رنگ نامعتبر است. مثال: aqua, red, blue, gold");
        ScorePlayerTeam team = board.addPlayerTeam(name);
        team.setColor(color);
        team.setAllowFriendlyFire(false);
        board.addPlayerToTeam(p.getScoreboardName(), team);
        TeamEvents.LEADERS.put(name, p.getUUID());
        TeamEvents.CHAT_ONLY.put(name, false);
        TeamEvents.GLOW.put(name, false);
        p.sendMessage(new StringTextComponent("تیم " + name + " ساخته شد."), p.getUUID());
        return 1;
    }

    private static int join(ServerPlayerEntity p, String name) {
        ServerScoreboard board = p.getLevel().getScoreboard();
        ScorePlayerTeam team = board.getPlayerTeam(name);
        if (team == null) return fail(p, "چنین تیمی وجود ندارد.");
        board.addPlayerToTeam(p.getScoreboardName(), team);
        p.sendMessage(new StringTextComponent("به تیم " + name + " پیوستی."), p.getUUID());
        return 1;
    }

    private static int leave(ServerPlayerEntity p) {
        ServerScoreboard board = p.getLevel().getScoreboard();
        ScorePlayerTeam team = board.getPlayersTeam(p.getScoreboardName());
        if (team == null) return fail(p, "عضو هیچ تیمی نیستی.");
        board.removePlayerFromTeam(p.getScoreboardName());
        p.sendMessage(new StringTextComponent("از تیم خارج شدی."), p.getUUID());
        return 1;
    }

    private static int remove(ServerPlayerEntity p, String targetName) {
        ServerScoreboard board = p.getLevel().getScoreboard();
        ScorePlayerTeam team = board.getPlayersTeam(p.getScoreboardName());
        if (team == null) return fail(p, "عضو تیم نیستی.");
        if (!p.getUUID().equals(TeamEvents.LEADERS.get(team.getName())))
            return fail(p, "فقط سازنده تیم می‌تواند عضو حذف کند.");
        ServerPlayerEntity target = p.getServer().getPlayerList().getPlayerByName(targetName);
        if (target == null || board.getPlayersTeam(target.getScoreboardName()) != team)
            return fail(p, "این بازیکن عضو تیم تو نیست.");
        board.removePlayerFromTeam(target.getScoreboardName());
        target.sendMessage(new StringTextComponent("از تیم حذف شدی."), target.getUUID());
        return 1;
    }

    private static int toggleChat(ServerPlayerEntity p) {
        ScorePlayerTeam team = p.getLevel().getScoreboard().getPlayersTeam(p.getScoreboardName());
        if (team == null) return fail(p, "عضو تیم نیستی.");
        boolean next = !TeamEvents.CHAT_ONLY.getOrDefault(team.getName(), false);
        TeamEvents.CHAT_ONLY.put(team.getName(), next);
        p.sendMessage(new StringTextComponent("چت تیمی: " + (next ? "روشن" : "خاموش")), p.getUUID());
        return 1;
    }

    private static int toggleGlow(ServerPlayerEntity p) {
        ScorePlayerTeam team = p.getLevel().getScoreboard().getPlayersTeam(p.getScoreboardName());
        if (team == null) return fail(p, "عضو تیم نیستی.");
        boolean next = !TeamEvents.GLOW.getOrDefault(team.getName(), false);
        TeamEvents.GLOW.put(team.getName(), next);
        for (String member : team.getPlayers()) {
            ServerPlayerEntity player = p.getServer().getPlayerList().getPlayerByName(member);
            if (player != null) player.setGlowing(next);
        }
        p.sendMessage(new StringTextComponent("Glow هم‌تیمی‌ها: " + (next ? "روشن" : "خاموش")), p.getUUID());
        return 1;
    }

    private static int togglePvp(ServerPlayerEntity p) {
        ScorePlayerTeam team = p.getLevel().getScoreboard().getPlayersTeam(p.getScoreboardName());
        if (team == null) return fail(p, "عضو تیم نیستی.");
        if (!p.getUUID().equals(TeamEvents.LEADERS.get(team.getName())))
            return fail(p, "فقط سازنده تیم می‌تواند PvP تیم را تغییر دهد.");
        boolean next = !team.isAllowFriendlyFire();
        team.setAllowFriendlyFire(next);
        p.sendMessage(new StringTextComponent("PvP داخل تیم: " + (next ? "روشن" : "خاموش")), p.getUUID());
        return 1;
    }

    private static ChatFormatting parseColor(String s) {
        try {
            ChatFormatting c = ChatFormatting.valueOf(s.toUpperCase());
            return c.isColor() ? c : null;
        } catch (IllegalArgumentException ex) { return null; }
    }

    private static int fail(ServerPlayerEntity p, String msg) {
        p.sendMessage(new StringTextComponent(msg), p.getUUID());
        return 0;
    }
}
