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
        try {
            available = Bukkit.getPluginManager().isPluginEnabled("PvPManager");
            if (available) {
                // Verify the class exists
                Class.forName("me.chancesd.pvpmanager.api.CombatPlayer");
            }
        } catch (Throwable t) {
            available = false;
        }
        return available;
    }

    /**
     * Check if a player is currently in combat.
     * Returns false if PvPManager is not available or on any error.
     */
    public static boolean isInCombat(Player player) {
        if (player == null) return false;
        if (!isAvailable()) return false;

        try {
            // Use reflection to avoid hard dependency
            Class<?> combatPlayerClass = Class.forName("me.chancesd.pvpmanager.api.CombatPlayer");
            java.lang.reflect.Method getMethod = combatPlayerClass.getMethod("get", Player.class);
            Object combatPlayer = getMethod.invoke(null, player);
            
            if (combatPlayer == null) return false;
            
            java.lang.reflect.Method isInCombatMethod = combatPlayerClass.getMethod("isInCombat");
            Object result = isInCombatMethod.invoke(combatPlayer);
            
            return Boolean.TRUE.equals(result);
        } catch (Throwable t) {
            // Silently fail - don't block players if we can't check
            return false;
        }
    }

    /**
     * Check if a player can use teleport commands.
     * Returns true if:
     * - PvPManager is not available (no restrictions)
     * - Player is not in combat
     * - Player has bypass permission
     */
    public static boolean canUseTeleports(Player player) {
        if (player == null) return false;
        
        // Check bypass permission first
        if (player.hasPermission("huskhomesmenus.pvpmanager.bypass")) {
            return true;
        }
        
        // If not available, allow by default
        if (!isAvailable()) return true;
        
        // Block if in combat
        return !isInCombat(player);
    }
}
