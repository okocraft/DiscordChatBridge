/*
 *     Copyright (c) 2025 Okocraft
 *
 *     This file is part of DiscordChatBridge.
 *
 *     DiscordChatBridge is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     DiscordChatBridge is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with DiscordChatBridge. If not, see <https://www.gnu.org/licenses/>.
 */

package net.okocraft.discordchatbridge.platform.bukkit;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.okocraft.discordchatbridge.DiscordBot;
import net.okocraft.discordchatbridge.DiscordChatBridgePlugin;
import net.okocraft.discordchatbridge.chat.ChatSystem;
import net.okocraft.discordchatbridge.command.ReloadCommand;
import net.okocraft.discordchatbridge.config.ConfigLoader;
import net.okocraft.discordchatbridge.listener.luckperms.FirstJoinListener;
import net.okocraft.discordchatbridge.logger.JavaLogger;
import net.okocraft.discordchatbridge.logger.LoggerWrapper;
import net.okocraft.discordchatbridge.platform.PlatformInfo;
import net.okocraft.discordchatbridge.util.ColorSerializer;
import net.okocraft.discordchatbridge.util.FirstJoinPlayerHolder;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.nio.file.Path;

public class DiscordChatBridgeBukkit extends JavaPlugin implements DiscordChatBridgePlugin {

    private LoggerWrapper wrappedLogger;
    private final BukkitPlatform bukkitPlatform = new BukkitPlatform(this);
    private final ReloadCommand reloadCommand = new ReloadCommand(this);
    private volatile ConfigLoader.ConfigPair config;

    private volatile DiscordBot bot;
    private ChatSystem chatSystem;
    private FirstJoinListener firstJoinListener;
    private volatile FirstJoinPlayerHolder firstJoinPlayers = new FirstJoinPlayerHolder();

    @Override
    public void onEnable() {
        this.wrappedLogger = new JavaLogger(this.getLogger());

        if (!this.load()) {
            this.getServer().getPluginManager().disablePlugin(this);
            return;
        }

        if (this.isLunaChatEnabled()) {
            this.chatSystem = new BukkitLunaChatSystem();
        } else {
            this.chatSystem = new PaperChatSystem();
        }

        this.registerCommand();
        this.enable();
    }

    void registerCommand() {
        this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> event.registrar().register(
                "dcbreload",
                "Reload config.yml amd format.yml",
                (BasicCommand) (source, args) -> {
                    var sender = source.getSender();
                    this.reloadCommand.processCommand(sender::hasPermission, sender::sendMessage);
                }
        ));
    }

    @Override
    public void onDisable() {
        this.disable();
    }

    @Override
    public @NotNull LoggerWrapper getWrappedLogger() {
        return this.wrappedLogger;
    }

    @Override
    public @NotNull Path getDataDirectory() {
        return this.getDataFolder().toPath();
    }

    @Override
    public @NotNull ConfigLoader.ConfigPair getSettings() {
        return this.config;
    }

    @Override
    public void setSettings(@NotNull ConfigLoader.ConfigPair config) {
        this.config = config;
    }

    public @NotNull DiscordBot getBot() {
        return this.bot;
    }

    @Override
    public @NotNull ChatSystem getChatSystem() {
        return this.chatSystem;
    }

    @Override
    public @NotNull PlatformInfo getPlatformInfo() {
        return this.bukkitPlatform;
    }

    @Override
    public void loginToDiscord() {
        this.bot = DiscordBot.login(this);
    }

    @Override
    public void shutdownBot() {
        var bot = this.bot;
        if (bot != null) {
            this.bot = null;
            bot.shutdown();
        }
    }

    @Override
    public void registerListeners() {
        this.getServer().getPluginManager().registerEvents(new BukkitServerListener(this), this);

        if (this.isLunaChatEnabled()) {
            this.getServer().getPluginManager().registerEvents(new BukkitLunaChatListener(this), this);
        } else {
            this.getServer().getPluginManager().registerEvents(new PaperChatListener(this),this);
        }
    }

    @Override
    public void unregisterListeners() {
        HandlerList.unregisterAll(this);
    }

    @Override
    public @NotNull FirstJoinPlayerHolder getFirstJoinPlayers() {
        return this.firstJoinPlayers;
    }

    @Override
    public void registerLuckPermsFirstJoinListener() {
        if (this.getServer().getPluginManager().getPlugin("LuckPerms") != null) {
            this.firstJoinPlayers = new FirstJoinPlayerHolder();
            this.firstJoinListener = new FirstJoinListener(this);
        }
    }

    @Override
    public void unregisterLuckPermsFirstJoinListener() {
        if (this.firstJoinListener != null) {
            this.firstJoinListener.unsubscribe();
            this.firstJoinListener = null;
        }
    }

    @Override
    public @NotNull String serializeColor(@NotNull Color color) {
        return ColorSerializer.adventure(color);
    }

    private boolean isLunaChatEnabled() {
        return this.getServer().getPluginManager().getPlugin("LunaChat") != null;
    }
}
