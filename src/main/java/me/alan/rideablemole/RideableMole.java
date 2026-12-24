java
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
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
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

import java.util.Arrays;
import java.util.List;
import java.util.Set;

public class RideableMole extends JavaPlugin implements Listener {

    private NamespacedKey moleKey;
    private NamespacedKey partKey;
    private NamespacedKey digModeKey;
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
        digModeKey = new NamespacedKey(this, "rideable_mole_dig_mode");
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

    @EventHandler
    public void onToggleDigMode(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.LEFT_CLICK_AIR && action != Action.LEFT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        Entity vehicle = player.getVehicle();
        if (vehicle == null || !vehicle.getPersistentDataContainer().has(moleKey, PersistentDataType.BYTE)) return;

        byte currentMode = vehicle.getPersistentDataContainer().getOrDefault(digModeKey, PersistentDataType.BYTE, (byte) 1);
        byte newMode = (currentMode == 1) ? (byte) 0 : (byte) 1;
        vehicle.getPersistentDataContainer().set(digModeKey, PersistentDataType.BYTE, newMode);

        if (newMode == 1) {
            player.sendActionBar(Component.text("⛏ Режим бурения: ВКЛЮЧЕН (крот копает)", NamedTextColor.GREEN));
            player.playSound(player.getLocation(), Sound.BLOCK_PISTON_EXTEND, 0.6f, 1.2f);
        } else {
            player.sendActionBar(Component.text("🐾 Режим прогулки: ВЫКЛЮЧЕН (крот не ломает блоки)", NamedTextColor.YELLOW));
            player.playSound(player.getLocation(), Sound.BLOCK_PISTON_CONTRACT, 0.6f, 1.2f);
        }
    }

    private void spawnCartoonMole(Location loc) {
        World world = loc.getWorld();

        Armadillo core = (Armadillo) world.spawnEntity(loc, EntityType.ARMADILLO);
        core.setInvisible(true);
        core.setSilent(true);
        core.setAdult();
        core.getPersistentDataContainer().set(moleKey, PersistentDataType.BYTE, (byte) 1);
        core.getPersistentDataContainer().set(digModeKey, PersistentDataType.BYTE, (byte) 1);

        addPart(core, "body", Material.BLUE_TERRACOTTA, new Vector3f(-0.45f, -0.05f, -0.55f), new Vector3f(0.90f, 0.78f, 1.15f));
        addPart(core, "body", Material.CYAN_TERRACOTTA, new Vector3f(-0.34f, -0.02f, -0.25f), new Vector3f(0.68f, 0.55f, 0.75f));

        addPart(core, "head", Material.BLUE_TERRACOTTA, new Vector3f(-0.38f, 0.15f, 0.38f), new Vector3f(0.76f, 0.65f, 0.55f));

        addPart(core, "head", Material.BLACK_CONCRETE, new Vector3f(-0.04f, 0.78f, 0.58f), new Vector3f(0.08f, 0.24f, 0.08f));
        addPart(core, "head", Material.BLACK_CONCRETE, new Vector3f(-0.18f, 0.75f, 0.56f), new Vector3f(0.07f, 0.20f, 0.07f));
        addPart(core, "head", Material.BLACK_CONCRETE, new Vector3f(0.11f, 0.75f, 0.56f), new Vector3f(0.07f, 0.20f, 0.07f));

        addPart(core, "head", Material.WHITE_CONCRETE, new Vector3f(-0.27f, 0.44f, 0.88f), new Vector3f(0.20f, 0.22f, 0.08f));
        addPart(core, "head", Material.WHITE_CONCRETE, new Vector3f(0.07f, 0.44f, 0.88f), new Vector3f(0.20f, 0.22f, 0.08f));
        addPart(core, "head", Material.BLACK_CONCRETE, new Vector3f(-0.19f, 0.48f, 0.92f), new Vector3f(0.09f, 0.11f, 0.06f));
        addPart(core, "head", Material.BLACK_CONCRETE, new Vector3f(0.10f, 0.48f, 0.92f), new Vector3f(0.09f, 0.11f, 0.06f));

        addPart(core, "head", Material.PINK_CONCRETE, new Vector3f(-0.16f, 0.28f, 0.88f), new Vector3f(0.32f, 0.24f, 0.26f));

        addPart(core, "head", Material.PINK_TERRACOTTA, new Vector3f(-0.41f, 0.22f, 0.68f), new Vector3f(0.10f, 0.16f, 0.20f));
        addPart(core, "head", Material.PINK_TERRACOTTA, new Vector3f(0.31f, 0.22f, 0.68f), new Vector3f(0.10f, 0.16f, 0.20f));
        addPart(core, "head", Material.RED_TERRACOTTA, new Vector3f(-0.18f, 0.18f, 0.89f), new Vector3f(0.36f, 0.07f, 0.07f));

        addPart(core, "left_arm", Material.PINK_TERRACOTTA, new Vector3f(-0.65f, -0.05f, 0.30f), new Vector3f(0.26f, 0.18f, 0.48f));
        addPart(core, "right_arm", Material.PINK_TERRACOTTA, new Vector3f(0.39f, -0.05f, 0.30f), new Vector3f(0.26f, 0.18f, 0.48f));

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
            event.getPlayer().sendActionBar(Component.text("Ахой! ЛКМ — вкл/выкл копание. Смотри вверх или вниз, чтобы менять высоту!", NamedTextColor.LIGHT_PURPLE));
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
Используйте код с осторожностью.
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
float yaw = core.getLocation().getYaw();
boolean isMoving = core.getVelocity().lengthSquared() > 0.002;
boolean isDigging = false;
if (rider != null) {
rider.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 60, 0, true, false, false));
Location eyeLoc = rider.getEyeLocation();
yaw = eyeLoc.getYaw();
float pitch = eyeLoc.getPitch();
core.setRotation(yaw, 0);
byte digMode = core.getPersistentDataContainer().getOrDefault(digModeKey, PersistentDataType.BYTE, (byte) 1);
boolean canDig = (digMode == 1);
Vector flatDir = eyeLoc.getDirection().setY(0).normalize();
double speed = canDig ? 0.24 : 0.34;
Vector velocity = flatDir.clone().multiply(speed);
if (canDig) {
if (pitch > 22.0f) {
velocity.setY(-0.22);
} else if (pitch < -22.0f) {
velocity.setY(0.26);
} else {
velocity.setY(core.isOnGround() ? 0.0 : -0.20);
}
if (tickCounter % 6 == 0) {
isDigging = digTunnel(core, flatDir, pitch);
}
} else {
velocity.setY(core.isOnGround() ? 0.0 : -0.25);
if (core.isOnGround() && isBlockInFront(core, flatDir)) {
velocity.setY(0.42);
}
}
core.setVelocity(velocity);
isMoving = true;
} else if (core instanceof LivingEntity living) {
yaw = living.getEyeLocation().getYaw();
}
animateMoleParts(core, yaw, isMoving, isDigging, tickCounter);
}
}
}
}.runTaskTimer(this, 0L, 1L);
}
private boolean isBlockInFront(Entity core, Vector flatDir) {
Block front = core.getLocation().add(flatDir.clone().multiply(0.9)).getBlock();
Block above = front.getRelative(0, 1, 0);
return front.getType().isSolid() && !above.getType().isSolid();
}
private void animateMoleParts(Entity core, float yaw, boolean isMoving, boolean isDigging, long tick) {
double animSpeed = isDigging ? 0.85 : (isMoving ? 0.55 : 0.12);
double wave = Math.sin(tick * animSpeed);
float bodyBob = (float) (isMoving ? Math.abs(wave) * 0.06 : wave * 0.025);
float headNod = (float) (isMoving ? Math.sin(tick * animSpeed) * 0.04 : Math.sin(tick * 0.1) * 0.02);
float armAmplitude = isDigging ? 0.25f : (isMoving ? 0.16f : 0.0f);
float leftArmSwing = (float) (Math.sin(tick * animSpeed) * armAmplitude);
float rightArmSwing = (float) (-Math.sin(tick * animSpeed) * armAmplitude);
float headYawOffset = isMoving ? 0.0f : (float) (Math.sin(tick * 0.07) * 15.0);
for (Entity part : core.getPassengers()) {
if (!(part instanceof BlockDisplay display)) continue;
String role = display.getPersistentDataContainer().get(partKey, PersistentDataType.STRING);
if (role == null) continue;
if (role.equals("head")) {
display.setRotation(yaw + headYawOffset, 0);
} else {
display.setRotation(yaw, 0);
}
Vector3f base = parseVector(display, "base:");
Vector3f scale = parseVector(display, "scale:");
if (base == null || scale == null) continue;
Vector3f animPos = new Vector3f(base.x, base.y + bodyBob, base.z);
AxisAngle4f leftRot = new AxisAngle4f(0, 0, 0, 1);
if (role.equals("head")) {
animPos.y += headNod;
} else if (role.equals("left_arm")) {
animPos.z += leftArmSwing;
animPos.y += Math.max(0, leftArmSwing * 0.5f);
leftRot = new AxisAngle4f(leftArmSwing * 1.6f, 1, 0, 0);
} else if (role.equals("right_arm")) {
animPos.z += rightArmSwing;
animPos.y += Math.max(0, rightArmSwing * 0.5f);
leftRot = new AxisAngle4f(rightArmSwing * 1.6f, 1, 0, 0);
}
display.setInterpolationDelay(0);
display.setInterpolationDuration(2);
display.setTransformation(new Transformation(animPos, leftRot, scale, new AxisAngle4f(0, 0, 0, 1)));
}
}
private Vector3f parseVector(Entity entity, String prefix) {
for (String tag : entity.getScoreboardTags()) {
if (tag.startsWith(prefix)) {
List parts = Arrays.asList(tag.substring(prefix.length()).split(":"));
return new Vector3f(
Float.parseFloat(String.valueOf(parts.get(0))),
Float.parseFloat(String.valueOf(parts.get(1))),
Float.parseFloat(String.valueOf(parts.get(2)))
);
}
}
return null;
}
private boolean digTunnel(Entity mole, Vector flatDir, float pitch) {
Location center = mole.getLocation().add(flatDir.clone().multiply(1.0));
if (pitch > 22.0f) {
center.add(0, -1, 0);
} else if (pitch < -22.0f) {
center.add(0, 1, 0);
}
boolean dugAny = false;
for (int y = 0; y <= 3; y++) {
for (int x = -1; x <= 1; x++) {
for (int z = -1; z <= 1; z++) {
Block block = center.clone().add(x, y, z).getBlock();
if (diggableBlocks.contains(block.getType())) {
mole.getWorld().spawnParticle(Particle.BLOCK, block.getLocation().add(0.5, 0.5, 0.5), 4, block.getBlockData());
block.setType(Material.AIR);
dugAny = true;
}
}
}
}
if (dugAny) {
mole.getWorld().playSound(mole.getLocation(), Sound.BLOCK_GRAVEL_BREAK, 0.5f, 0.75f);
}
return dugAny;
}
}
