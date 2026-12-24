package me.alan.rideablemole;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;

import org.joml.*;
import java.util.*;

public class MoleListener implements Listener {
    private final RideableMole plugin;
    private long tick = 0;
    private final Set<Material> diggable = Set.of(
            Material.DIRT, Material.GRASS_BLOCK, Material.COARSE_DIRT, Material.PODZOL, Material.MYCELIUM,
            Material.ROOTED_DIRT, Material.SAND, Material.RED_SAND, Material.GRAVEL, Material.CLAY,
            Material.STONE, Material.DEEPSLATE, Material.ANDESITE, Material.DIORITE, Material.GRANITE,
            Material.TUFF, Material.NETHERRACK, Material.SOUL_SAND, Material.SOUL_SOIL
    );

    public MoleListener(RideableMole plugin) { this.plugin = plugin; }

    @EventHandler
    public void onSpawn(PlayerInteractEvent e) {
        ItemStack item = e.getItem();
        if (item == null || !item.hasItemMeta() || e.getClickedBlock() == null) return;
        if (!item.getItemMeta().getPersistentDataContainer().has(plugin.moleKey, PersistentDataType.BYTE)) return;
        e.setCancelled(true);
        plugin.spawnCartoonMole(e.getClickedBlock().getLocation().add(0.5, 1, 0.5));
        if (e.getPlayer().getGameMode() != GameMode.CREATIVE) item.setAmount(item.getAmount() - 1);
    }

    @EventHandler
    public void onToggle(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || (e.getAction() != Action.LEFT_CLICK_AIR && e.getAction() != Action.LEFT_CLICK_BLOCK)) return;
        Player p = e.getPlayer();
        Entity v = p.getVehicle();
        if (v == null || !v.getPersistentDataContainer().has(plugin.moleKey, PersistentDataType.BYTE)) return;
        byte next = v.getPersistentDataContainer().getOrDefault(plugin.digModeKey, PersistentDataType.BYTE, (byte) 1) == 1 ? (byte) 0 : (byte) 1;
        v.getPersistentDataContainer().set(plugin.digModeKey, PersistentDataType.BYTE, next);
        p.sendActionBar(Component.text(next == 1 ? "⛏ Бурение: ВКЛ" : "🐾 Прогулка: ВЫКЛ (не копает)", next == 1 ? NamedTextColor.GREEN : NamedTextColor.YELLOW));
        p.playSound(p.getLocation(), next == 1 ? Sound.BLOCK_PISTON_EXTEND : Sound.BLOCK_PISTON_CONTRACT, 0.6f, 1.2f);
    }

    @EventHandler
    public void onRide(PlayerInteractEntityEvent e) {
        Entity c = e.getRightClicked();
        Entity core = c.getPersistentDataContainer().has(plugin.moleKey, PersistentDataType.BYTE) ? c :
                (c.getPersistentDataContainer().has(plugin.partKey, PersistentDataType.STRING) ? c.getVehicle() : null);
        if (core == null) return;
        e.setCancelled(true);
        if (core.getPassengers().stream().noneMatch(p -> p instanceof Player)) {
            core.addPassenger(e.getPlayer());
            e.getPlayer().sendActionBar(Component.text("Ахой! ЛКМ — вкл/выкл копание. Взгляд вверх/вниз — высота!", NamedTextColor.LIGHT_PURPLE));
        }
    }

    @EventHandler
    public void onSuffocate(EntityDamageEvent e) {
        if (e.getCause() == EntityDamageEvent.DamageCause.SUFFOCATION && e.getEntity().getVehicle() != null &&
                e.getEntity().getVehicle().getPersistentDataContainer().has(plugin.moleKey, PersistentDataType.BYTE)) e.setCancelled(true);
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        if (!e.getEntity().getPersistentDataContainer().has(plugin.moleKey, PersistentDataType.BYTE)) return;
        e.getEntity().getPassengers().stream().filter(p -> p.getPersistentDataContainer().has(plugin.partKey, PersistentDataType.STRING)).forEach(Entity::remove);
    }

    public void startTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                tick++;
                for (World w : Bukkit.getWorlds()) {
                    for (Entity core : w.getEntities()) {
                        if (!core.getPersistentDataContainer().has(plugin.moleKey, PersistentDataType.BYTE)) continue;
                        Player rider = core.getPassengers().stream().filter(p -> p instanceof Player).map(p -> (Player) p).findFirst().orElse(null);
                        float yaw = (core instanceof LivingEntity l) ? l.getEyeLocation().getYaw() : core.getLocation().getYaw();
                        boolean moving = core.getVelocity().lengthSquared() > 0.002, digging = false;
                        if (rider != null) {
                            rider.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 60, 0, true, false, false));
                            Location eye = rider.getEyeLocation();
                            yaw = eye.getYaw();
                            float pitch = eye.getPitch();
                            core.setRotation(yaw, 0);
                            boolean canDig = core.getPersistentDataContainer().getOrDefault(plugin.digModeKey, PersistentDataType.BYTE, (byte) 1) == 1;
                            Vector dir = eye.getDirection().setY(0).normalize();
                            Vector vel = dir.clone().multiply(canDig ? 0.24 : 0.34);
                            if (canDig) {
                                vel.setY(pitch > 22f ? -0.22 : (pitch < -22f ? 0.26 : (core.isOnGround() ? 0.0 : -0.20)));
                                if (tick % 6 == 0) digging = dig(core, dir, pitch);
                            } else {
                                vel.setY(core.isOnGround() ? 0.0 : -0.25);
                                Block f = core.getLocation().add(dir.clone().multiply(0.9)).getBlock();
                                if (core.isOnGround() && f.getType().isSolid() && !f.getRelative(0, 1, 0).getType().isSolid()) vel.setY(0.42);
                            }
                            core.setVelocity(vel);
                            moving = true;
                        }
                        animate(core, yaw, moving, digging);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void animate(Entity core, float yaw, boolean moving, boolean digging) {
        double spd = digging ? 0.85 : (moving ? 0.55 : 0.12);
        float bob = (float) (moving ? Math.abs(Math.sin(tick * spd)) * 0.06 : Math.sin(tick * spd) * 0.025);
        float amp = digging ? 0.25f : (moving ? 0.16f : 0.0f);
        float lArm = (float) (Math.sin(tick * spd) * amp), rArm = -lArm;
        float hYaw = moving ? 0.0f : (float) (Math.sin(tick * 0.07) * 15.0);
        for (Entity part : core.getPassengers()) {
            if (!(part instanceof BlockDisplay d)) continue;
            String role = d.getPersistentDataContainer().get(plugin.partKey, PersistentDataType.STRING);
            if (role == null) continue;
            d.setRotation(role.equals("head") ? yaw + hYaw : yaw, 0);
            Vector3f base = vec(d, "base:"), scale = vec(d, "scale:");
            if (base == null || scale == null) continue;
            Vector3f pos = new Vector3f(base.x, base.y + bob, base.z);
            AxisAngle4f rot = new AxisAngle4f(0, 0, 0, 1);
            if (role.equals("left_arm")) { pos.z += lArm; pos.y += Math.max(0, lArm * 0.5f); rot = new AxisAngle4f(lArm * 1.6f, 1, 0, 0); }
            else if (role.equals("right_arm")) { pos.z += rArm; pos.y += Math.max(0, rArm * 0.5f); rot = new AxisAngle4f(rArm * 1.6f, 1, 0, 0); }
            d.setInterpolationDelay(0); d.setInterpolationDuration(2);
            d.setTransformation(new Transformation(pos, rot, scale, new AxisAngle4f(0, 0, 0, 1)));
        }
    }

    private Vector3f vec(Entity e, String p) {
        for (String t : e.getScoreboardTags()) if (t.startsWith(p)) {
            List s = Arrays.asList(t.substring(p.length()).split(":"));
            return new Vector3f(Float.parseFloat(String.valueOf(s.get(0))), Float.parseFloat(String.valueOf(s.get(1))), Float.parseFloat(String.valueOf(s.get(2))));
        }
        return null;
    }

    private boolean dig(Entity m, Vector dir, float pitch) {
        Location c = m.getLocation().add(dir.clone().multiply(1.0)).add(0, pitch > 22f ? -1 : (pitch < -22f ? 1 : 0), 0);
        boolean dug = false;
        for (int y = 0; y <= 3; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            Block b = c.clone().add(x, y, z).getBlock();
            if (diggable.contains(b.getType())) {
                m.getWorld().spawnParticle(Particle.BLOCK, b.getLocation().add(0.5, 0.5, 0.5), 4, b.getBlockData());
                b.setType(Material.AIR); dug = true;
            }
        }
        if (dug) m.getWorld().playSound(m.getLocation(), Sound.BLOCK_GRAVEL_BREAK, 0.5f, 0.75f);
        return dug;
    }
}
