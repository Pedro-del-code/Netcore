package dev.networkcore.menu;

import dev.networkcore.message.MessageService;
import dev.networkcore.teleport.LocationService;
import dev.networkcore.teleport.TeleportService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Menu de seleção de modos. Usa apenas inventário de baú, que o Geyser
 * exibe normalmente no Bedrock (nada de bigorna, placa ou livro, que são
 * interfaces problemáticas no Bedrock). Também há o atalho /modos [modo].
 */
public final class ModeMenu implements Listener {

    /** Identifica os inventários que pertencem a este menu. */
    private static final class Holder implements InventoryHolder {
        private Inventory inventory;
        private final Map<Integer, String> slots = new HashMap<>();

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final JavaPlugin plugin;
    private final MessageService messages;
    private final LocationService locations;
    private final TeleportService teleports;

    public ModeMenu(JavaPlugin plugin, MessageService messages,
                    LocationService locations, TeleportService teleports) {
        this.plugin = plugin;
        this.messages = messages;
        this.locations = locations;
        this.teleports = teleports;
    }

    /** Remove o itálico padrão de nomes e descrições de itens. */
    public static Component noItalic(Component component) {
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    /** IDs dos modos definidos em menu.modes (para tab-complete). */
    public Set<String> modeIds() {
        ConfigurationSection modes = plugin.getConfig().getConfigurationSection("menu.modes");
        return modes == null ? Set.of() : modes.getKeys(false);
    }

    public void open(Player player) {
        ConfigurationSection menu = plugin.getConfig().getConfigurationSection("menu");
        ConfigurationSection modes = plugin.getConfig().getConfigurationSection("menu.modes");
        if (menu == null || modes == null) {
            plugin.getLogger().warning("Seção 'menu.modes' ausente no config.yml.");
            return;
        }

        int rows = Math.max(1, Math.min(6, menu.getInt("rows", 3)));
        Holder holder = new Holder();
        Inventory inventory = Bukkit.createInventory(holder, rows * 9,
                messages.parse(menu.getString("title", "Modos de Jogo")));
        holder.inventory = inventory;

        // Preenchimento de fundo (opcional)
        String fillerName = menu.getString("filler", "");
        Material filler = fillerName.isEmpty() ? null : Material.matchMaterial(fillerName);
        if (filler != null) {
            ItemStack pane = new ItemStack(filler);
            ItemMeta meta = pane.getItemMeta();
            meta.displayName(Component.empty());
            pane.setItemMeta(meta);
            for (int i = 0; i < inventory.getSize(); i++) {
                inventory.setItem(i, pane);
            }
        }

        for (String id : modes.getKeys(false)) {
            ConfigurationSection mode = modes.getConfigurationSection(id);
            if (mode == null) {
                continue;
            }
            int slot = mode.getInt("slot", -1);
            if (slot < 0 || slot >= inventory.getSize()) {
                plugin.getLogger().warning("Modo '" + id + "': slot " + slot + " fora do menu.");
                continue;
            }
            Material material = Material.matchMaterial(mode.getString("material", "STONE"));
            if (material == null || !material.isItem()) {
                plugin.getLogger().warning("Modo '" + id + "': material inválido. Usando STONE.");
                material = Material.STONE;
            }
            ItemStack item = new ItemStack(material);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(noItalic(messages.parse(mode.getString("name", id))));
            List<Component> lore = mode.getStringList("lore").stream()
                    .map(line -> noItalic(messages.parse(line))).toList();
            meta.lore(lore);
            item.setItemMeta(meta);
            inventory.setItem(slot, item);
            holder.slots.put(slot, id);
        }
        player.openInventory(inventory);
    }

    /** Leva o jogador ao modo (usado pelo clique no menu e por /modos [modo]). */
    public void select(Player player, String modeId) {
        ConfigurationSection mode = plugin.getConfig().getConfigurationSection("menu.modes." + modeId);
        if (mode == null) {
            messages.send(player, "mode-unknown", MessageService.ph("mode", modeId));
            return;
        }
        String label = mode.getString("label", modeId);
        String permission = mode.getString("permission", "");
        if (!permission.isEmpty() && !player.hasPermission(permission)) {
            messages.send(player, "mode-no-permission", MessageService.ph("mode", label));
            return;
        }
        Location destination = locations.getWarp(mode.getString("warp", modeId));
        if (destination == null) {
            messages.send(player, "mode-unavailable", MessageService.ph("mode", label));
            return;
        }
        teleports.teleport(player, destination, label);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Holder holder)) {
            return;
        }
        event.setCancelled(true); // nada pode ser retirado/colocado no menu
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }
        String modeId = holder.slots.get(event.getSlot());
        if (modeId != null) {
            player.closeInventory();
            select(player, modeId);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Holder) {
            event.setCancelled(true);
        }
    }
}
