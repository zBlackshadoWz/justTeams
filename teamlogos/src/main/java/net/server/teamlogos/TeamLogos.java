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
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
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
    private NamespacedKey settingsButtonKey;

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
        settingsButtonKey = new NamespacedKey(this, "settings_icon_button");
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

    // Inject a real button into justTeams' existing settings inventory, without editing gui.yml.
    @EventHandler(priority = EventPriority.NORMAL)
    public void onSettingsMenuOpen(InventoryOpenEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (top.getSize() != 27 || !looksLikeTeamSettings(top)) return;
        if (!(event.getPlayer() instanceof Player player)) return;

        Bukkit.getScheduler().runTask(this, () -> {
            if (player.getOpenInventory().getTopInventory() != top) return;
            Team team = justTeams.getTeamManager().getPlayerTeam(player.getUniqueId());
            if (team == null || !team.getOwnerUuid().equals(player.getUniqueId())) return;

            ItemStack button = new ItemStack(Material.ITEM_FRAME);
            ItemMeta meta = button.getItemMeta();
            String icon = storage.getTeamCustomData(team.getId(), DATA_KEY).orElse("");
            meta.setDisplayName(ChatColor.AQUA + "Change team icon " + ChatColor.WHITE + icon);
            meta.setLore(List.of(
                ChatColor.GRAY + "Choose an individual logo for your team.",
                ChatColor.YELLOW + "Click to open the icon selector."
            ));
            meta.getPersistentDataContainer().set(settingsButtonKey, PersistentDataType.BYTE, (byte) 1);
            button.setItemMeta(meta);
            top.setItem(12, button);
        });
    }

    private boolean looksLikeTeamSettings(Inventory inventory) {
        if (inventory.getSize() != 27) return false;

        // justTeams can localize item names, so identify the settings controls
        // by their configured slots and visible text rather than fixed materials.
        ItemStack color = inventory.getItem(10);
        ItemStack tag = inventory.getItem(11);
        ItemStack description = inventory.getItem(13);
        if (!isUsableMenuItem(color) || !isUsableMenuItem(tag) || !isUsableMenuItem(description)) {
            return false;
        }

        String colorText = itemText(color);
        String tagText = itemText(tag);
        String descriptionText = itemText(description);

        boolean colorControl = containsAny(colorText, "color", "colour", "colores", "color del");
        boolean tagControl = containsAny(tagText, "tag", "etiqueta", "etiquet", "prefix", "prefijo");
        boolean descriptionControl = containsAny(descriptionText, "description", "descripcion", "descripción", "desc");

        return colorControl && tagControl && descriptionControl;
    }

    private boolean isUsableMenuItem(ItemStack item) {
        return item != null && item.getType() != Material.AIR && item.hasItemMeta();
    }

    private String itemText(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        StringBuilder text = new StringBuilder();
        if (meta.hasDisplayName()) text.append(ChatColor.stripColor(meta.getDisplayName())).append(' ');
        if (meta.hasLore() && meta.getLore() != null) {
            for (String line : meta.getLore()) text.append(ChatColor.stripColor(line)).append(' ');
        }
        return text.toString().toLowerCase(java.util.Locale.ROOT);
    }

    private boolean containsAny(String text, String... terms) {
        for (String term : terms) if (text.contains(term)) return true;
        return false;
    }

    private boolean isMaterial(ItemStack item, Material material) {
        return item != null && item.getType() == material;
    }

    @EventHandler
    public void onIconClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof IconMenu menu)) {
            if (event.getRawSlot() == 12 && event.getClickedInventory() == top) {
                ItemStack clicked = event.getCurrentItem();
                if (clicked != null && clicked.hasItemMeta()
                        && clicked.getItemMeta().getPersistentDataContainer().has(settingsButtonKey, PersistentDataType.BYTE)) {
                    event.setCancelled(true);
                    if (event.getWhoClicked() instanceof Player player) {
                        Team team = justTeams.getTeamManager().getPlayerTeam(player.getUniqueId());
                        if (team != null && team.getOwnerUuid().equals(player.getUniqueId())) openSelector(player, team);
                        else player.sendMessage(ChatColor.RED + "Only the team owner can change its icon.");
                    }
                }
            }
            return;
        }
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