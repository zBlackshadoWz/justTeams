package net.server.teamlogos;

import eu.kotori.justTeams.JustTeams;
import eu.kotori.justTeams.storage.IDataStorage;
import eu.kotori.justTeams.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.UUID;

public final class TeamLogos extends JavaPlugin implements Listener {
    public static final String DATA_KEY = "teamlogos.icon";
    private static final int ICON_COUNT = 32;
    private static final Material[] ICON_MATERIALS = {
        Material.WHITE_WOOL, Material.ORANGE_WOOL, Material.MAGENTA_WOOL, Material.LIGHT_BLUE_WOOL,
        Material.YELLOW_WOOL, Material.LIME_WOOL, Material.PINK_WOOL, Material.GRAY_WOOL,
        Material.LIGHT_GRAY_WOOL, Material.CYAN_WOOL, Material.PURPLE_WOOL, Material.BLUE_WOOL,
        Material.BROWN_WOOL, Material.GREEN_WOOL, Material.RED_WOOL, Material.BLACK_WOOL,
        Material.WHITE_CONCRETE, Material.ORANGE_CONCRETE, Material.MAGENTA_CONCRETE, Material.LIGHT_BLUE_CONCRETE,
        Material.YELLOW_CONCRETE, Material.LIME_CONCRETE, Material.PINK_CONCRETE, Material.GRAY_CONCRETE,
        Material.LIGHT_GRAY_CONCRETE, Material.CYAN_CONCRETE, Material.PURPLE_CONCRETE, Material.BLUE_CONCRETE,
        Material.BROWN_CONCRETE, Material.GREEN_CONCRETE, Material.RED_CONCRETE, Material.BLACK_CONCRETE
    };

    private JustTeams justTeams;
    private IDataStorage storage;

    @Override
    public void onEnable() {
        if (Bukkit.getPluginManager().getPlugin("justTeams") == null) {
            getLogger().severe("justTeams 2.8.5 was not found. Disabling TeamLogos.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        justTeams = JustTeams.getInstance();
        if (justTeams == null || justTeams.getStorageManager() == null ||
                (storage = justTeams.getStorageManager().getStorage()) == null) {
            getLogger().severe("Could not access the justTeams storage API. Disabling TeamLogos.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        if (getCommand("teamicon") != null) getCommand("teamicon").setExecutor(this);
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new TeamLogosExpansion(this).register();
            getLogger().info("PlaceholderAPI expansion registered: %teamlogos_icon%");
        } else {
            getLogger().warning("PlaceholderAPI not found. Icon selection works, but placeholders will not resolve.");
        }
        getLogger().info("TeamLogos enabled.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used in-game.");
            return true;
        }
        Team team = justTeams.getTeamManager().getPlayerTeam(player.getUniqueId());
        if (team == null) {
            player.sendMessage(ChatColor.RED + "You are not in a team.");
            return true;
        }
        if (!team.getOwnerUuid().equals(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "Only the team owner can change its icon.");
            return true;
        }
        openSelector(player, team);
        return true;
    }

    private void openSelector(Player player, Team team) {
        IconMenu holder = new IconMenu(team.getId());
        Inventory inventory = Bukkit.createInventory(holder, 54, ChatColor.DARK_AQUA + "Choose your team icon");
        holder.inventory = inventory;

        String selected = storage.getTeamCustomData(team.getId(), DATA_KEY).orElse("");
        for (int i = 0; i < ICON_COUNT; i++) {
            String glyph = glyph(i);
            ItemStack item = new ItemStack(ICON_MATERIALS[i]);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(ChatColor.AQUA + "Icon " + (i + 1) + " " + ChatColor.WHITE + glyph);
            meta.setLore(List.of(
                ChatColor.GRAY + "Click to use this team icon",
                (glyph.equals(selected) ? ChatColor.GREEN + "Currently selected" : ChatColor.YELLOW + "Select icon")
            ));
            item.setItemMeta(meta);
            inventory.setItem(i, item);
        }

        ItemStack clear = new ItemStack(Material.BARRIER);
        ItemMeta clearMeta = clear.getItemMeta();
        clearMeta.setDisplayName(ChatColor.RED + "Remove team icon");
        clearMeta.setLore(List.of(ChatColor.GRAY + "Your team will have no icon."));
        clear.setItemMeta(clearMeta);
        inventory.setItem(49, clear);
        player.openInventory(inventory);
    }

    @EventHandler
    public void onIconClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof IconMenu menu)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) return;

        Team team = justTeams.getTeamManager().getPlayerTeam(player.getUniqueId());
        if (team == null || team.getId() != menu.teamId || !team.getOwnerUuid().equals(player.getUniqueId())) {
            player.closeInventory();
            player.sendMessage(ChatColor.RED + "You are no longer the owner of this team.");
            return;
        }

        int slot = event.getRawSlot();
        if (slot >= 0 && slot < ICON_COUNT) {
            String glyph = glyph(slot);
            if (storage.setTeamCustomData(team.getId(), DATA_KEY, glyph)) {
                player.sendMessage(ChatColor.GREEN + "Your team icon has been updated: " + glyph);
            } else {
                player.sendMessage(ChatColor.RED + "Could not save your team icon.");
            }
            player.closeInventory();
        } else if (slot == 49) {
            boolean removed = storage.removeTeamCustomData(team.getId(), DATA_KEY);
            player.sendMessage(removed ? ChatColor.GREEN + "Your team icon has been removed." :
                    ChatColor.YELLOW + "Your team did not have a saved icon.");
            player.closeInventory();
        }
    }

    public String getIcon(UUID playerId) {
        if (playerId == null || justTeams == null || storage == null) return "";
        Team team = justTeams.getTeamManager().getPlayerTeam(playerId);
        if (team == null) return "";
        return storage.getTeamCustomData(team.getId(), DATA_KEY).orElse("");
    }

    public static String glyph(int index) {
        return new String(Character.toChars(0xE000 + index));
    }

    private static final class IconMenu implements InventoryHolder {
        private final int teamId;
        private Inventory inventory;
        private IconMenu(int teamId) { this.teamId = teamId; }
        @Override public Inventory getInventory() { return inventory; }
    }
}