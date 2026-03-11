package net.chumbucket.huskhomesmenus;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

public final class CommandSimulator {

    private CommandSimulator() {
    }

    /**
     * Simulates a player typing a command in chat to check if any protection
     * plugins (like CombatLogX, WorldGuard, PvPManager) block it.
     *
     * @param player  The player simulating the command
     * @param command The command to simulate (must start with /)
     * @return true if a plugin cancelled the event (meaning it's blocked), false
     *         otherwise
     */
    public static boolean isCommandCancelled(Player player, String command) {
        if (player == null || command == null || !command.startsWith("/")) {
            return false;
        }

        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(player, command);
        Bukkit.getPluginManager().callEvent(event);

        return event.isCancelled();
    }
}
