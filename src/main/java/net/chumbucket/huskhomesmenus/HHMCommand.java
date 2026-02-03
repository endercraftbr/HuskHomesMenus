/*
 * Copyright © 2025 Sorekill
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */

package net.chumbucket.huskhomesmenus;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class HHMCommand implements CommandExecutor {

    private final HuskHomesMenus plugin;
    private final HHMConfig config;

    private static final LegacyComponentSerializer AMP = LegacyComponentSerializer.legacyAmpersand();

    public HHMCommand(HuskHomesMenus plugin, HHMConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (sender instanceof Player p && config != null && config.isWorldDisabled(p.getWorld())) {
            config.sendDisabledWorldMessage(p);
            return true;
        }

        // /hhm reload
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("huskhomesmenus.reload")) {
                sender.sendMessage(
                        AMP.deserialize(config.prefix())
                                .append(AMP.deserialize("&cVocê não tem permissão para fazer isso."))
                );
                return true;
            }

            boolean ok = plugin.fullReload();
            sender.sendMessage(
                    AMP.deserialize(config.prefix())
                            .append(AMP.deserialize(ok ? "&aHuskHomesMenus recarregado." : "&cFalha no recarregamento. Verifique o console."))
            );
            return true;
        }

        // /hhm version
        if (args.length == 1 && args[0].equalsIgnoreCase("version")) {
            if (!sender.hasPermission("huskhomesmenus.admin")) {
                sender.sendMessage(
                        AMP.deserialize(config.prefix())
                                .append(AMP.deserialize("&cVocê não tem permissão para fazer isso."))
                );
                return true;
            }

            if (!plugin.getConfig().getBoolean("update_checker.enabled", true)) {
                sender.sendMessage(
                        AMP.deserialize(config.prefix())
                                .append(AMP.deserialize("&cVerificador de atualização está desativado no config.yml."))
                );
                return true;
            }

            UpdateChecker checker = plugin.getUpdateChecker();
            if (checker == null) {
                sender.sendMessage(
                        AMP.deserialize(config.prefix())
                                .append(AMP.deserialize("&cVerificador de atualização não inicializado."))
                );
                return true;
            }

            sender.sendMessage(
                    AMP.deserialize(config.prefix())
                            .append(AMP.deserialize("&7Verificando atualizações..."))
            );

            // ✅ Folia/Paper/Spigot safe: hop back via Sched (player scheduler if player, global otherwise)
            checker.checkNowAsync().thenAccept(result -> runToSender(sender, () -> {
                if (result == null) {
                    sender.sendMessage(
                            AMP.deserialize(config.prefix())
                                    .append(AMP.deserialize("&cNão foi possível verificar atualizações."))
                    );
                    return;
                }

                String current = safe(result.currentVersion());
                String latest = safe(result.latestVersion());

                switch (result.status()) {
                    case UP_TO_DATE -> sender.sendMessage(
                            AMP.deserialize(config.prefix())
                                    .append(AMP.deserialize("&aHuskHomesMenus está atualizado. &7(Atual: &f" + current + "&7)"))
                    );

                    case OUTDATED -> {
                        sender.sendMessage(
                                AMP.deserialize(config.prefix())
                                        .append(AMP.deserialize("&eUma nova atualização do HuskHomesMenus está disponível!"))
                        );
                        sender.sendMessage(
                                AMP.deserialize(config.prefix())
                                        .append(AMP.deserialize("&7Atual: &f" + current + " &7→ Mais recente: &a" + latest))
                        );
                        sender.sendMessage(
                                AMP.deserialize(config.prefix())
                                        .append(AMP.deserialize("&7Spigot: &fhttps://www.spigotmc.org/resources/huskhomesmenus-1-21-x.130925/"))
                        );
                    }

                    default -> {
                        sender.sendMessage(
                                AMP.deserialize(config.prefix())
                                        .append(AMP.deserialize("&cNão foi possível determinar a versão mais recente no momento."))
                        );
                        sender.sendMessage(
                                AMP.deserialize(config.prefix())
                                        .append(AMP.deserialize("&7Atual: &f" + current))
                        );
                    }
                }
            })).exceptionally(ex -> {
                runToSender(sender, () -> sender.sendMessage(
                        AMP.deserialize(config.prefix())
                                .append(AMP.deserialize("&cNão foi possível verificar atualizações."))
                ));
                if (config.debug()) ex.printStackTrace();
                return null;
            });

            return true;
        }

        sender.sendMessage(
                AMP.deserialize(config.prefix())
                        .append(AMP.deserialize("&eUso: /hhm reload &7| &e/hhm version"))
        );
        return true;
    }

    private static void runToSender(CommandSender sender, Runnable task) {
        if (task == null) return;
        if (sender instanceof Player p) {
            Sched.run(p, task);
        } else {
            Sched.run(task);
        }
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }
}
