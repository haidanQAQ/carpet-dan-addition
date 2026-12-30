package com.haidan.carpetdan;

import carpet.CarpetExtension;
import carpet.CarpetServer;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;

public class CarpetDanAdditionExtension implements CarpetExtension {
    private static final Gson GSON = new Gson();
    private static boolean settingsRegistered;

    @Override
    public void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        BotMemoCommand.register(dispatcher);
        CameraModeCommand.register(dispatcher);
        StatsCommand.register(dispatcher);
        MergedTntCommand.register(dispatcher);
        SummonCountCommand.register(dispatcher);
    }

    /**
     * Register our rules into Carpet's own {@link carpet.settings.SettingsManager}, so they show up
     * in {@code /carpet} with their own category like every other Carpet Additions mod does.
     */
    @Override
    public void onGameStarted() {
        if (!settingsRegistered) {
            int before = CarpetServer.settingsManager.getCarpetRules().size();
            CarpetServer.settingsManager.parseSettingsClass(CarpetDanSettings.class);
            int added = CarpetServer.settingsManager.getCarpetRules().size() - before;
            if (added <= 0) {
                CarpetDanAddition.LOGGER.warn("No carpet rules were registered by {}", CarpetDanAddition.MOD_NAME);
                return;
            }
            CarpetServer.settingsManager.registerRuleObserver((source, rule, value) -> {
                if (source != null && "enhancedStonecutter".equals(rule.name())) {
                    var players = source.getServer().getPlayerList();
                    if (players != null && !players.getPlayers().isEmpty()) EnhancedStonecutter.sync(players);
                }
            });
            settingsRegistered = true;
            CarpetDanAddition.LOGGER.info("registered {} carpet rule(s)", added);
        }
    }

    @Override
    public void onServerLoaded(net.minecraft.server.MinecraftServer server) {
        CarpetDanSettings.resetRuntimeCaches();
        BotMemoCommand.loadPersisted(server);
    }

    @Override
    public void onServerLoadedWorlds(net.minecraft.server.MinecraftServer server) {
        MergedPearlTracker.onServerStarted(server);
    }

    @Override
    public void onServerClosed(net.minecraft.server.MinecraftServer server) {
        BotSign.clear(server);
        BotMemoCommand.onServerClosed(server);
        MergedPearlTracker.onServerClosed(server);
        MergedTntTracker.clear(server);
    }

    /** Called from the stopServer TAIL mixin after worlds and saved data have finished closing. */
    public static void onServerDoneClosing(net.minecraft.server.MinecraftServer server) {
        BotSign.clear(server);
        BotMemoCommand.onServerDoneClosing(server);
        MergedPearlTracker.onServerDoneClosing(server);
        MergedTntTracker.clear(server);
        FancyFakePlayerName.onServerStopped();
    }

    @Override
    public void onTick(net.minecraft.server.MinecraftServer server) {
        BotSign.tick(server);
        FancyFakePlayerName.tick(server);
    }

    @Override
    public Map<String, String> canHasTranslations(String lang) {
        String path = "assets/" + CarpetDanAddition.MOD_ID + "/lang/" + lang + ".json";
        try (InputStream in = CarpetDanAdditionExtension.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                return Collections.emptyMap();
            }
            Map<String, String> map = GSON.fromJson(
                    new InputStreamReader(in, StandardCharsets.UTF_8),
                    new TypeToken<Map<String, String>>() {
                    }.getType()
            );
            return map == null ? Collections.emptyMap() : map;
        } catch (Exception e) {
            CarpetDanAddition.LOGGER.warn("Failed to load translations for {}", lang, e);
            return Collections.emptyMap();
        }
    }

    @Override
    public String version() {
        return CarpetDanAddition.VERSION;
    }
}
