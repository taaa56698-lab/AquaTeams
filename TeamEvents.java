package com.aquateams;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class TeamEvents {
    public static final Map<String, UUID> LEADERS = new ConcurrentHashMap<>();
    public static final Map<String, Boolean> CHAT_ONLY = new ConcurrentHashMap<>();
    public static final Map<String, Boolean> GLOW = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayerEntity sender = event.getPlayer();
        ScorePlayerTeam team = sender.getLevel().getScoreboard().getPlayersTeam(sender.getScoreboardName());
        if (team == null || !CHAT_ONLY.getOrDefault(team.getName(), false)) return;

        event.setCanceled(true);
        String formatted = "<" + sender.getName().getString() + "> " + event.getMessage();
        for (String member : team.getPlayers()) {
            ServerPlayerEntity recipient = sender.getServer().getPlayerList().getPlayerByName(member);
            if (recipient != null)
                recipient.sendMessage(new StringTextComponent(formatted), sender.getUUID());
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayerEntity) ||
            !(event.getTarget() instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity attacker = (ServerPlayerEntity) event.getEntity();
        ServerPlayerEntity target = (ServerPlayerEntity) event.getTarget();
        ScorePlayerTeam a = attacker.getLevel().getScoreboard().getPlayersTeam(attacker.getScoreboardName());
        ScorePlayerTeam b = target.getLevel().getScoreboard().getPlayersTeam(target.getScoreboardName());
        if (a != null && a == b && !a.isAllowFriendlyFire()) event.setCanceled(true);
    }
}
