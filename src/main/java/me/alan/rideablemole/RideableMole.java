package me.alan.rideablemole;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.Set;

public class RideableMole extends JavaPlugin implements Listener {

    private NamespacedKey moleKey;
    private NamespacedKey partKey;
    private long tickCounter = 0;

    private final Set<Material> diggableBlocks = Set.of(
            Material.DIRT, Material.GRASS_BLOCK, Material.COARSE_DIRT,
            Material.PODZOL, Material.MYCELIUM, Material.ROOTED_DIRT,
            Material.SAND, Material.RED_SAND, Material.GRAVEL,
            Material.CLAY, Material.STONE, Material.DEEPSLATE,
            Material.ANDESITE, Material.DIORITE, Material.GRANITE,
            Material.TUFF, Material.NETHERRACK, Material.SOUL_SAND, Material.SOUL_SOIL
    );

    @Override
    public void onEnable() {
        moleKey = new NamespacedKey(this, "rideable_mole_core");
        partKey = new NamespacedKey(this, "rideable_mole_part");
        Bukkit.getPluginManager().registerEvents(this, this);
        startMoleTask();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;

        ItemStack item = new ItemStack(Material.ARMADILLO_SPAWN_EGG);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Тот самый Кротик (Ездовой)", NamedTextColor.AQUA));
        meta.getPersistentDataContainer().set(moleKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);

        player.getInventory().addItem(item);
        player.sendMessage(Component.text("Ты получил призыв Кротика из мультика!", NamedTextColor.GREEN));
        return true;
    }

    @EventHandler
    public void onSpawnMole(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        if (!item.getItemMeta().getPersistentDataContainer().has(moleKey, PersistentDataType.BYTE)) return;
        if (event.getClickedBlock() == null) return;

        event.setCancelled(true);
        Location spawnLoc = event.getClickedBlock().getLocation().add(0.5, 1, 0.5);
        spawnCartoonMole(spawnLoc);

        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) {
            item.setAmount(item.getAmount() - 1);
        }
    }

    private void spawnCartoonMole(Location loc) {
        World world = loc.getWorld();

        Armadillo core = (Armadillo) world.spawnEntity(loc, EntityType.ARMADILLO);
        core.setInvisible(true);
        core.setSilent(true);
        core.setAdult();
        core.getPersistentDataContainer().set(moleKey, PersistentDataType.BYTE, (byte) 1);

        // 1. Туловище — иссиня-чёрный бархат (синяя терракота / чёрный бетон)
        addPart(core, "body", Material.BLUE_TERRACOTTA, new Vector3f(-0.45f, -0.05f, -0.55f), new Vector3f(0.90f, 0.78f, 1.15f));
        // Животик чуть светлее (серо-синий бетон)
        addPart(core, "body", Material.CYAN_TERRACOTTA, new Vector3f(-0.34f, -0.02f, -0.25f), new Vector3f(0.68f, 0.55f, 0.75f));

        // 2. Круглая голова Кротика
        addPart(core, "head", Material.BLUE_TERRACOTTA, new Vector3f(-0.38f, 0.15f, 0.38f), new Vector3f(0.76f, 0.65f, 0.55f));

        // 3. Фирменные три волосинки-хохолка на макушке
        addPart(core, "head", Material.BLACK_CONCRETE, new Vector3f(-0.04f, 0.78f, 0.58f), new Vector3f(0.08f, 0.24f, 0.08f));
        addPart(core, "head", Material.BLACK_CONCRETE, new Vector3f(-0.18f, 0.75f, 0.56f), new Vector3f(0.07f, 0.20f, 0.07f));
        addPart(core, "head", Material.BLACK_CONCRETE, new Vector3f(0.11f, 0.75f, 0.56f), new Vector3f(0.07f, 0.20f, 0.07f));

        // 4. Большие белые глаза со зрачками
        addPart(core, "head", Material.WHITE_CONCRETE, new Vector3f(-0.27f, 0.44f, 0.88f), new Vector3f(0.20f, 0.22f, 0.08f));
        addPart(core, "head", Material.WHITE_CONCRETE, new Vector3f(0.07f, 0.44f, 0.88f), new Vector3f(0.20f, 0.22f, 0.08f));
        addPart(core, "head", Material.BLACK_CONCRETE, new Vector3f(-0.19f, 0.48f, 0.92f), new Vector3f(0.09f, 0.11f, 0.06f));
        addPart(core, "head", Material.BLACK_CONCRETE, new Vector3f(0.10f, 0.48f, 0.92f), new Vector3f(0.09f, 0.11f, 0.06f));

        // 5. Большой розовый нос-картошка
        addPart(core, "head", Material.PINK_CONCRETE, new Vector3f(-0.16f, 0.28f, 0.88f), new Vector3f(0.32f, 0.24f, 0.26f));

        // 6. Румяные розовые щёчки и улыбка
        addPart(core, "head", Material.PINK_TERRACOTTA, new Vector3f(-0.41f, 0.22f, 0.68f), new Vector3f(0.10f, 0.16f, 0.20f));
        addPart(core, "head", Material.PINK_TERRACOTTA, new Vector3f(0.31f, 0.22f, 0.68f), new Vector3f(0.10f, 0.16f, 0.20f));
        addPart(core, "head", Material.RED_TERRACOTTA, new Vector3f(-0.18f, 0.18f, 0.89f), new Vector3f(0.36f, 0.07f, 0.07f));

        // 7. Передние розовые лапки-лопаты (с тегами left_arm / right_arm для анимации копания)
        addPart(core, "left_arm", Material.PINK_TERRACOTTA, new Vector3f(-0.65f, -0.05f, 0.30f), new Vector3f(0.26f, 0.18f, 0.48f));
        addPart(core, "right_arm", Material.PINK_TERRACOTTA, new Vector3f(0.39f, -0.05f, 0.30f), new Vector3f(0.26f, 0.18f, 0.48f));

        // 8. Задние розовые лапки и маленький хвостик
        addPart(core, "leg", Material.PINK_TERRACOTTA, new Vector3f(-0.56f, -0.10f, -0.45f), new Vector3f(0.24f, 0.16f, 0.40f));
        addPart(core, "leg", Material.PINK_TERRACOTTA, new Vector3f(0.32f, -0.10f, -0.45f), new Vector3f(0.24f, 0.16f, 0.40f));
        addPart(core, "body", Material.BLACK_CONCRETE, new Vector3f(-0.10f, 0.18f, -0.68f), new Vector3f(0.20f, 0.20f, 0.20f));
    }

    private void addPart(Entity core, String partRole, Material material, Vector3f translation, Vector3f scale) {
        BlockDisplay display = (BlockDisplay) core.getWorld().spawnEntity(core.getLocation(), EntityType.BLOCK_DISPLAY);
        display.setBlock(material.createBlockData());
        display.setTransformation(new Transformation(
                translation,
                new AxisAngle4f(0, 0, 0, 1),
                scale,
                new AxisAngle4f(0, 0, 0, 1)
        ));
        display.setInterpolationDuration(2);
        display.setTeleportDuration(2);
        display.getPersistentDataContainer().set(partKey, PersistentDataType.STRING, partRole);

        // Сохраняем базовую позицию детали в score/тегах, чтобы анимировать относительно неё
        display.addScoreboardTag("base:" + translation.x + ":" + translation.y + ":" + translation.z);
        display.addScoreboardTag("scale:" + scale.x + ":" + scale.y + ":" + scale.z);

        core.addPassenger(display);
    }

    @EventHandler
    public void onRideMole(PlayerInteractEntityEvent event) {
        Entity clicked = event.getRightClicked();
        Entity core = null;

        if (clicked.getPersistentDataContainer().has(moleKey, PersistentDataType.BYTE)) {
            core = clicked;
        } else if (clicked.getPersistentDataContainer().has(partKey, PersistentDataType.STRING) && clicked.getVehicle() != null) {
            core = clicked.getVehicle();
        }

        if (core == null) return;
        event.setCancelled(true);

        boolean hasPlayer = core.getPassengers().stream().anyMatch(e -> e instanceof Player);
        if (!hasPlayer) {
            core.addPassenger(event.getPlayer());
            event.getPlayer().sendActionBar(Component.text("Ахой! Смотри прямо — едем ровно, смотри вниз/вверх — копаем!", NamedTextColor.LIGHT_PURPLE));
        }
    }

    @EventHandler
    public void onSuffocate(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.SUFFOCATION) return;
        Entity entity = event.getEntity();
        if (entity.getVehicle() != null && entity.getVehicle().getPersistentDataContainer().has(moleKey, PersistentDataType.BYTE)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onMoleDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        if (!entity.getPersistentDataContainer().has(moleKey, PersistentDataType.BYTE)) return;

        for (Entity passenger : entity.getPassengers()) {
            if (passenger.getPersistentDataContainer().has(partKey, PersistentDataType.STRING)) {
                passenger.remove();
            }
        }
    }

    private void startMoleTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                tickCounter++;

                for (World world : Bukkit.getWorlds()) {
                    for (Entity core : world.getEntities()) {
                        if (!core.getPersistentDataContainer().has(moleKey, PersistentDataType.BYTE)) continue;

                        Player rider = null;
                        for (Entity p : core.getPassengers()) {
                            if (p instanceof Player pl) {
                                rider = pl;
                                break;
                            }
                        }

