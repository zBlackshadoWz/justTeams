package net.server.teamlogos;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;

public final class TeamLogosExpansion extends PlaceholderExpansion {
    private final TeamLogos plugin;

    public TeamLogosExpansion(TeamLogos plugin) {
        this.plugin = plugin;
    }

    @Override public String getIdentifier() { return "teamlogos"; }
    @Override public String getAuthor() { return "TeamLogos"; }
    @Override public String getVersion() { return plugin.getDescription().getVersion(); }
    @Override public boolean persist() { return true; }

    @Override
    public String onPlaceholderRequest(Player player, String params) {
        if (player == null) return "";
        if (params.equalsIgnoreCase("icon")) return plugin.getIcon(player.getUniqueId());
        return null;
    }
}