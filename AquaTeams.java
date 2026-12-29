package com.aquateams;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.MinecraftForge;

@Mod(AquaTeams.MOD_ID)
public class AquaTeams {
    public static final String MOD_ID = "aquateams";

    public AquaTeams() {
        MinecraftForge.EVENT_BUS.register(TeamCommands.class);
        MinecraftForge.EVENT_BUS.register(TeamEvents.class);
    }
}
