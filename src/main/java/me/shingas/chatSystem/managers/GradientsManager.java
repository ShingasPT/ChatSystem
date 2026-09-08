package me.shingas.chatSystem.managers;

import me.shingas.chatSystem.data.ChatPerm;
import me.shingas.chatSystem.utils.Perms;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import me.shingas.chatSystem.data.CustomConfig;
import me.shingas.chatSystem.data.GradientData;
import me.shingas.chatSystem.utils.MM;
import me.shingas.chatSystem.utils.Placeholders;

import java.util.*;

public class GradientsManager implements Listener {

    private static final List<Integer> GRADIENT_SLOTS = List.of(
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    );

    private static final int REMOVE_SLOT = 49;
    private static final int MENU_SIZE = 54;

    private final JavaPlugin plugin;
    private final CustomConfig gradientsConfig;
    private final NickDataManager nickDataManager;

    private volatile Map<String, GradientData> gradients = Map.of();

    public GradientsManager(
            JavaPlugin plugin,
            CustomConfig gradientsConfig,
            NickDataManager nickDataManager
    ) {
        this.plugin = plugin;
        this.gradientsConfig = gradientsConfig;
        this.nickDataManager = nickDataManager;

        loadGradients();

        plugin.getServer()
            .getPluginManager()
            .registerEvents(this, plugin);
    }

    // --------------------------------------------------
    // Gradient data
    // --------------------------------------------------

    public void loadGradients() {
        Map<String, GradientData> loadedGradients = new LinkedHashMap<>();

        ConfigurationSection section =
                gradientsConfig.get().getConfigurationSection("Gradients");

        if (section == null) {
            plugin.getLogger().warning(
                    "No 'Gradients' section found in gradients.yml."
            );
            return;
        }

        for (String key : section.getKeys(false)) {

            ConfigurationSection gradientSection =
                    section.getConfigurationSection(key);

            if (gradientSection == null) {
                continue;
            }

            String name = gradientSection.getString("name", key);
            String itemName = gradientSection.getString("item", "PAPER");

            String gradientStart =
                    gradientSection.getString("gradientStart", "#ffffff");

            String gradientEnd =
                    gradientSection.getString("gradientEnd", "#aaaaaa");

            String permission =
                    gradientSection.getString(
                            "permission",
                            "chatsystem.gradients." + key
                    );

            Material material =
                    Material.matchMaterial(itemName.toUpperCase());

            if (material == null) {
                plugin.getLogger().warning(
                        "Invalid material '" + itemName
                                + "' for gradient '" + key
                                + "'. Using PAPER."
                );

                material = Material.PAPER;
            }

            loadedGradients.put(
                    key,
                    new GradientData(
                            key,
                            name,
                            material,
                            gradientStart,
                            gradientEnd,
                            permission
                    )
            );
        }

        gradients = Collections.unmodifiableMap(loadedGradients);
    }

    public GradientData getGradientById(String id) {
        if (id == null) {
            return null;
        }

        return gradients.get(id);
    }

    public Collection<GradientData> getGradients() {
        return Collections.unmodifiableCollection(gradients.values());
    }

    // --------------------------------------------------
    // GUI
    // --------------------------------------------------

    public void openMenu(Player player) {

        loadGradients();

        GradientMenuHolder holder = new GradientMenuHolder();

        Inventory inventory = Bukkit.createInventory(
                holder,
                MENU_SIZE,
                MM.mm("<#a6ff9e>Gradients")
        );

        holder.setInventory(inventory);

        fillBackground(inventory);

        int index = 0;

        for (GradientData gradient : gradients.values()) {

            if (index >= GRADIENT_SLOTS.size()) {
                break;
            }

            int slot = GRADIENT_SLOTS.get(index);

            inventory.setItem(
                    slot,
                    createGradientItem(player, gradient)
            );

            holder.setGradient(slot, gradient);

            index++;
        }

        inventory.setItem(
                REMOVE_SLOT,
                createRemoveItem()
        );

        player.openInventory(inventory);
    }

    private void fillBackground(Inventory inventory) {

        ItemStack filler =
                new ItemStack(Material.GRAY_STAINED_GLASS_PANE);

        ItemMeta meta = filler.getItemMeta();

        meta.displayName(Component.empty());

        filler.setItemMeta(meta);

        for (int i = 0; i < inventory.getSize(); i++) {
            inventory.setItem(i, filler);
        }

        for (int slot : GRADIENT_SLOTS) {
            inventory.setItem(slot, null);
        }

        inventory.setItem(REMOVE_SLOT, null);
    }

    private ItemStack createGradientItem(
            Player player,
            GradientData gradient
    ) {

        ItemStack item = new ItemStack(gradient.item());

        ItemMeta meta = item.getItemMeta();

        String gradientName =
                "<gradient:"
                        + gradient.gradientStart()
                        + ":"
                        + gradient.gradientEnd()
                        + ">"
                        + escapeMiniMessage(gradient.name())
                        + "</gradient>";

        meta.displayName(
                MM.mm(gradientName)
                        .decoration(TextDecoration.ITALIC, false)
        );

        List<Component> lore = new ArrayList<>();

        lore.add(
                MM.mm("<gray>Click to select this gradient.")
                        .decoration(TextDecoration.ITALIC, false)
        );

        boolean unlocked =
                hasGradientPermission(player, gradient);

        lore.add(Component.empty());

        lore.add(
                MM.mm(
                        unlocked
                                ? "<green>Unlocked"
                                : "<red>Locked"
                ).decoration(TextDecoration.ITALIC, false)
        );

        String selected =
                nickDataManager.getSelectedGradient(
                        player.getUniqueId()
                );

        if (gradient.id().equalsIgnoreCase(selected)) {

            lore.add(Component.empty());

            lore.add(
                    MM.mm("<#7dff7d>Currently selected")
                            .decoration(
                                    TextDecoration.ITALIC,
                                    false
                            )
            );
        }

        if (!Perms.has(player, ChatPerm.ADMIN)) {

            lore.add(Component.empty());

            lore.add(
                    MM.mm(
                            "<dark_gray>Permission:</dark_gray> <gray>"
                                    + escapeMiniMessage(
                                    getGradientPermissionNode(
                                            gradient
                                    )
                            )
                                    + "</gray>"
                    ).decoration(
                            TextDecoration.ITALIC,
                            false
                    )
            );
        }

        meta.lore(lore);

        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

        item.setItemMeta(meta);

        return item;
    }

    private ItemStack createRemoveItem() {

        ItemStack item = new ItemStack(Material.BARRIER);

        ItemMeta meta = item.getItemMeta();

        meta.displayName(
                MM.mm("<red>Remove Gradient")
                        .decoration(TextDecoration.ITALIC, false)
        );

        meta.lore(
                List.of(
                        MM.mm(
                                "<gray>Click to clear your selected gradient."
                        ).decoration(
                                TextDecoration.ITALIC,
                                false
                        )
                )
        );

        item.setItemMeta(meta);

        return item;
    }

    // --------------------------------------------------
    // Inventory handling
    // --------------------------------------------------

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {

        if (!(event.getInventory().getHolder()
                instanceof GradientMenuHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        int slot = event.getRawSlot();

        if (slot < 0 || slot >= event.getInventory().getSize()) {
            return;
        }

        String prefix = prefix();

        // Remove selected gradient
        if (slot == REMOVE_SLOT) {

            nickDataManager.setSelectedGradient(
                    player.getUniqueId(),
                    "none"
            );

            player.closeInventory();

            player.sendMessage(
                    MM.mm(
                            "<prefix> <green>Your nickname gradient has been removed.",
                            Placeholders.p(
                                    "prefix",
                                    prefix
                            )
                    )
            );

            return;
        }

        GradientData gradient =
                holder.getGradient(slot);

        if (gradient == null) {
            return;
        }

        // Permission check
        if (!hasGradientPermission(player, gradient)) {

            player.sendMessage(
                    MM.mm(
                            "<prefix> <red>You do not have permission to use this gradient.",
                            Placeholders.p(
                                    "prefix",
                                    prefix
                            )
                    )
            );

            return;
        }

        // Select gradient
        nickDataManager.setSelectedGradient(
                player.getUniqueId(),
                gradient.id()
        );

        player.closeInventory();

        Component message = MM.mm(
                "<prefix> <green>Selected gradient <gradient><green>!",
                Placeholders.p(
                        "prefix",
                        prefix
                ),
                Placeholders.p(
                        "gradient",
                        "<gradient:"
                                + gradient.gradientStart()
                                + ":"
                                + gradient.gradientEnd()
                                + ">"
                                + gradient.name()
                                + "</gradient>"
                )
        );

        player.sendMessage(message);
    }

    // --------------------------------------------------
    // Permissions
    // --------------------------------------------------

    public boolean hasGradientPermission(
            Player player,
            GradientData gradient
    ) {

        String explicit = gradient.permission();

        if (explicit != null && !explicit.isBlank()) {
            return player.hasPermission(explicit);
        }

        return Perms.has(player, ChatPerm.GRADIENT_PRESET, gradient.id());
    }

    public String getGradientPermissionNode(
            GradientData gradient
    ) {

        String explicit = gradient.permission();

        if (explicit != null && !explicit.isBlank()) {
            return explicit;
        }

        return ChatPerm.GRADIENT_PRESET.of(gradient.id());
    }

    // --------------------------------------------------
    // Utilities
    // --------------------------------------------------

    private String prefix() {
        return plugin.getConfig()
                .getString("Prefix", "");
    }

    private String escapeMiniMessage(String text) {

        if (text == null) {
            return "";
        }

        return text
                .replace("<", "\\<")
                .replace(">", "\\>");
    }

    // --------------------------------------------------
    // Inventory holder
    // --------------------------------------------------

    public static class GradientMenuHolder
            implements InventoryHolder {

        private Inventory inventory;

        private final Map<Integer, GradientData> gradientsBySlot =
                new HashMap<>();

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        public void setGradient(
                int slot,
                GradientData gradient
        ) {
            gradientsBySlot.put(slot, gradient);
        }

        public GradientData getGradient(int slot) {
            return gradientsBySlot.get(slot);
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }
}
