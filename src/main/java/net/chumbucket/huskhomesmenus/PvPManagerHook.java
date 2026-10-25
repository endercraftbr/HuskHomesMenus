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

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import me.chancesd.pvpmanager.player.CombatPlayer;

/**
 * Optional integration with PvPManager plugin.
 * Checks if players are in combat to prevent teleportation exploits.
 */
public final class PvPManagerHook {

    private static Boolean available = null;

    /**
     * Check if PvPManager is installed and enabled.
     */
    public static boolean isAvailable() {
        if (available != null) return available;
        if (Bukkit.getPluginManager().isPluginEnabled("PvPManager")) {
            available = true;
        } else {
            available = false;
        }
        return available;
    }

    /**
     * Check if a player can use teleport commands.
     * Returns true if PvPManager is not available, player is not in combat,
     * or player has bypass permission.
     */
    public static boolean canUseTeleports(Player player) {
        if (player == null) return false;

        // Check bypass permission first
        if (player.hasPermission("huskhomesmenus.pvpmanager.bypass")) {
            return true;
        }

        // If not available, allow by default
        if (!isAvailable()) return true;

        try {
            CombatPlayer combatPlayer = CombatPlayer.get(player);
            if (combatPlayer == null) return true;
            return !combatPlayer.isInCombat();
        } catch (Throwable t) {
            // Silently fail - don't block players if we can't check
            return true;
        }
    }
}
