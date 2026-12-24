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
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.Set;

public class RideableMole extends JavaPlugin implements Listener {

    private NamespacedKey moleKey;
    private NamespacedKey partKey;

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
        meta.displayName(Component.text("Ездовой Крот (3D Модель)", NamedTextColor.GOLD));
        meta.getPersistentDataContainer().set(moleKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);

        player.getInventory().addItem(item);
        player.sendMessage(Component.text("Ты получил призыв 3D Ездового Крота!", NamedTextColor.GREEN));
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
        spawnBlockMole(spawnLoc);

        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) {
            item.setAmount(item.getAmount() - 1);
        }
    }

    private void spawnBlockMole(Location loc) {
        World world = loc.getWorld();

        Armadillo core = (Armadillo) world.spawnEntity(loc, EntityType.ARMADILLO);
        core.setInvisible(true);
        core.setSilent(true);
        core.setAdult();
        core.getPersistentDataContainer().set(moleKey, PersistentDataType.BYTE, (byte) 1);

        addPart(core, Material.BROWN_WOOL, new Vector3f(-0.45f, -0.1f, -0.6f), new Vector3f(0.9f, 0.7f, 1.2f));
        addPart(core, Material.BROWN_TERRACOTTA, new Vector3f(-0.35f, 0.0f, 0.45f), new Vector3f(0.7f, 0.55f, 0.45f));
        addPart(core, Material.PINK_TERRACOTTA, new Vector3f(-0.18f, 0.1f, 0.85f), new Vector3f(0.36f, 0.28f, 0.25f));
        addPart(core, Material.BLACK_CONCRETE, new Vector3f(-0.36f, 0.35f, 0.65f), new Vector3f(0.08f, 0.08f, 0.08f));
        addPart(core, Material.BLACK_CONCRETE, new Vector3f(0.28f, 0.35f, 0.65f), new Vector3f(0.08f, 0.08f, 0.08f));
        addPart(core, Material.PINK_TERRACOTTA, new Vector3f(-0.62f, -0.12f, 0.35f), new Vector3f(0.25f, 0.15f, 0.45f));
        addPart(core, Material.PINK_TERRACOTTA, new Vector3f(0.37f, -0.12f, 0.35f), new Vector3f(0.25f, 0.15f, 0.45f));
        addPart(core, Material.WHITE_CONCRETE, new Vector3f(-0.60f, -0.12f, 0.78f), new Vector3f(0.21f, 0.08f, 0.15f));
        addPart(core, Material.WHITE_CONCRETE, new Vector3f(0.39f, -0.12f, 0.78f), new Vector3f(0.21f, 0.08f, 0.15f));
        addPart(core, Material.PINK_TERRACOTTA, new Vector3f(-0.55f, -0.12f, -0.45f), new Vector3f(0.2f, 0.15f, 0.35f));
        addPart(core, Material.PINK_TERRACOTTA, new Vector3f(0.35f, -0.12f, -0.45f), new Vector3f(0.2f, 0.15f, 0.35f));
        addPart(core, Material.PINK_TERRACOTTA, new Vector3f(-0.1f, 0.15f, -0.75f), new Vector3f(0.2f, 0.2f, 0.2f));
    }

    private void addPart(Entity core, Material material, Vector3f translation, Vector3f scale) {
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
        display.getPersistentDataContainer().set(partKey, PersistentDataType.BYTE, (byte) 1);

        core.addPassenger(display);
    }

    @EventHandler
    public void onRideMole(PlayerInteractEntityEvent event) {
        Entity clicked = event.getRightClicked();
        Entity core = null;

        if (clicked.getPersistentDataContainer().has(moleKey, PersistentDataType.BYTE)) {
            core = clicked;
        } else if (clicked.getPersistentDataContainer().has(partKey, PersistentDataType.BYTE) && clicked.getVehicle() != null) {
            core = clicked.getVehicle();
        }

        if (core == null) return;
        event.setCancelled(true);

        boolean hasPlayer = core.getPassengers().stream().anyMatch(e -> e instanceof Player);
        if (!hasPlayer) {
            core.addPassenger(event.getPlayer());
            event.getPlayer().sendActionBar(Component.text("Ты верхом на 3D-кроте! Смотри вперёд или вниз, чтобы рыть тоннель.", NamedTextColor.GOLD));
        }
    }

    @EventHandler
    public void onMoleDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        if (!entity.getPersistentDataContainer().has(moleKey, PersistentDataType.BYTE)) return;

        for (Entity passenger : entity.getPassengers()) {
            if (passenger.getPersistentDataContainer().has(partKey, PersistentDataType.BYTE)) {
                passenger.remove();
            }
        }
    }

    private void startMoleTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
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

                        if (rider == null) continue;

                        Location eyeLoc = rider.getEyeLocation();
                        Vector dir = eyeLoc.getDirection().normalize();

                        float yaw = eyeLoc.getYaw();
                        core.setRotation(yaw, 0);
                        for (Entity part : core.getPassengers()) {
                            if (part instanceof BlockDisplay) {
                                part.setRotation(yaw, 0);
                            }
                        }

                        double speed = 0.45;
                        Vector velocity = dir.clone().multiply(speed);
                        if (!core.isOnGround() && dir.getY() > -0.2) {
                            velocity.setY(-0.3);
                        }
                        core.setVelocity(velocity);

                        digTunnel(core, dir);
                    }
                }
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void digTunnel(Entity mole, Vector dir) {
        Location base = mole.getLocation().add(dir.clone().multiply(1.2));
        boolean dugAny = false;

        for (int y = 0; y <= 1; y++) {
            for (int x = -1; x <= 0; x++) {
                Block block = base.clone().add(x * 0.5, y, 0).getBlock();
                if (diggableBlocks.contains(block.getType())) {
                    mole.getWorld().spawnParticle(Particle.BLOCK, block.getLocation().add(0.5, 0.5, 0.5), 6, block.getBlockData());
                    block.setType(Material.AIR);
                    dugAny = true;
                }
            }
        }

        if (dugAny) {
            mole.getWorld().playSound(mole.getLocation(), Sound.BLOCK_GRAVEL_BREAK, 0.5f, 0.7f);
        }
    }
}

