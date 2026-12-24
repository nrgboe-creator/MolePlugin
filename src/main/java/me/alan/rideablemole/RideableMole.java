package me.alan.rideablemole;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Transformation;
import org.joml.*;

public class RideableMole extends JavaPlugin {
    public NamespacedKey moleKey, partKey, digModeKey;

    @Override
    public void onEnable() {
        moleKey = new NamespacedKey(this, "mole_core");
        partKey = new NamespacedKey(this, "mole_part");
        digModeKey = new NamespacedKey(this, "mole_dig");
        Bukkit.getPluginManager().registerEvents(new MoleListener(this), this);
        new MoleListener(this).startTask();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;
        ItemStack item = new ItemStack(Material.ARMADILLO_SPAWN_EGG);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Тот самый Кротик (Ездовой)", NamedTextColor.AQUA));
        meta.getPersistentDataContainer().set(moleKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        p.getInventory().addItem(item);
        p.sendMessage(Component.text("Кротик получен!", NamedTextColor.GREEN));
        return true;
    }

    public void spawnCartoonMole(Location loc) {
        Armadillo core = (Armadillo) loc.getWorld().spawnEntity(loc, EntityType.ARMADILLO);
        core.setInvisible(true); core.setSilent(true); core.setAdult();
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

    private void addPart(Entity core, String role, Material mat, Vector3f tr, Vector3f sc) {
        BlockDisplay d = (BlockDisplay) core.getWorld().spawnEntity(core.getLocation(), EntityType.BLOCK_DISPLAY);
        d.setBlock(mat.createBlockData());
        d.setTransformation(new Transformation(tr, new AxisAngle4f(0, 0, 0, 1), sc, new AxisAngle4f(0, 0, 0, 1)));
        d.setInterpolationDuration(2); d.setTeleportDuration(2);
        d.getPersistentDataContainer().set(partKey, PersistentDataType.STRING, role);
        d.addScoreboardTag("base:" + tr.x + ":" + tr.y + ":" + tr.z);
        d.addScoreboardTag("scale:" + sc.x + ":" + sc.y + ":" + sc.z);
        core.addPassenger(d);
    }
}
