package com.nikita.naturaldisaster;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import org.bukkit.GameMode;
import org.bukkit.Location;

public class Main extends JavaPlugin {

    private final Map<String, BukkitRunnable> activeDisasters = new HashMap<>();

    @Override
    public void onEnable() {
        getLogger().info("NaturaleDisasterPlugin включен!");
    }

    @Override
    public void onDisable() {
        getLogger().info("NaturaleDisasterPlugin выключен!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (command.getName().equalsIgnoreCase("disaster")) {

            if (args.length < 1) {
                sender.sendMessage("Использование: /disaster <тип> ... или /disaster stop <тип>|all");
                return true;
            }

            // Остановка катастроф
            if (args[0].equalsIgnoreCase("stop")) {
                if (args.length < 2) {
                    sender.sendMessage("Использование: /disaster stop <тип>|all");
                    return true;
                }

                String type = args[1].toLowerCase();

                if (type.equals("all")) {
                    for (Map.Entry<String, BukkitRunnable> entry : activeDisasters.entrySet()) {
                        entry.getValue().cancel();
                        if (entry.getKey().equals("acidrain")) {
                            World world = (sender instanceof Player) ? ((Player) sender).getWorld() : Bukkit.getWorlds().get(0);
                            world.setStorm(false);
                        }
                    }
                    activeDisasters.clear();
                    sender.sendMessage("✅ Все катастрофы остановлены!");
                    return true;
                }

                BukkitRunnable disaster = activeDisasters.get(type);
                if (disaster != null) {
                    disaster.cancel();
                    activeDisasters.remove(type);
                    if (type.equals("acidrain")) {
                        World world = (sender instanceof Player) ? ((Player) sender).getWorld() : Bukkit.getWorlds().get(0);
                        world.setStorm(false);
                    }
                    sender.sendMessage("✅ Катастрофа '" + type + "' остановлена!");
                } else {
                    sender.sendMessage("❌ Катастрофа '" + type + "' не активна.");
                }
                return true;
            }

            // Запуск катастроф
            if (args.length < 8) {
                sender.sendMessage("Использование: /disaster <тип> x1 y1 z1 x2 y2 z2 duration");
                return true;
            }

            String type = args[0].toLowerCase();

            try {
                int x1 = Integer.parseInt(args[1]);
                int y1 = Integer.parseInt(args[2]);
                int z1 = Integer.parseInt(args[3]);
                int x2 = Integer.parseInt(args[4]);
                int y2 = Integer.parseInt(args[5]);
                int z2 = Integer.parseInt(args[6]);
                int duration = Integer.parseInt(args[7]);

                World world = (sender instanceof Player) ? ((Player) sender).getWorld() : Bukkit.getWorlds().get(0);

                int minX = Math.min(x1, x2);
                int maxX = Math.max(x1, x2);
                int minY = Math.min(y1, y2);
                int maxY = Math.max(y1, y2);
                int minZ = Math.min(z1, z2);
                int maxZ = Math.max(z1, z2);

                switch (type) {
                    case "thunder" -> startThunder(world, sender, minX, maxX, minY, maxY, minZ, maxZ, duration);
                    case "acidrain" -> startAcidRain(world, sender, minX, maxX, minY, maxY, minZ, maxZ, duration);
                    case "monsterstorm" -> startMonsterStorm(world, sender, minX, maxX, minY, maxY, minZ, maxZ, duration);
                    case "earthquake" -> startEarthquake(world, sender, minX, maxX, minY, maxY, minZ, maxZ, duration);
                    default -> sender.sendMessage("Неизвестный тип катастрофы!");
                }

            } catch (NumberFormatException e) {
                sender.sendMessage("Координаты и длительность должны быть числами!");
            }

            return true;
        }

        return false;
    }

    private void startThunder(World world, CommandSender sender,
                              int minX, int maxX, int minY, int maxY, int minZ, int maxZ, int duration) {

        Random random = new Random();

        BukkitRunnable runnable = new BukkitRunnable() {
            int elapsed = 0;

            @Override
            public void run() {
                if (elapsed >= duration) {
                    cancel();
                    activeDisasters.remove("thunder");
                    sender.sendMessage("⚡ Катастрофа 'Гроза' завершена!");
                    return;
                }

                int x = minX + random.nextInt(maxX - minX + 1);
                int z = minZ + random.nextInt(maxZ - minZ + 1);
                int y = world.getHighestBlockYAt(x, z);

                Location loc = new Location(world, x, y, z);
                world.strikeLightning(loc);
                world.createExplosion(loc, 5.0F, true, true);

                elapsed += 2;
            }
        };
        runnable.runTaskTimer(this, 0, 10);
        activeDisasters.put("thunder", runnable);
        sender.sendMessage("⚡ Гроза началась!");
    }

    private void startAcidRain(World world, CommandSender sender,
                               int minX, int maxX, int minY, int maxY, int minZ, int maxZ, int duration) {

        Random random = new Random();
        world.setStorm(true);
        world.setThundering(false);

        BukkitRunnable runnable = new BukkitRunnable() {
            int elapsed = 0;

            @Override
            public void run() {
                if (elapsed >= duration * 20) {
                    world.setStorm(false);
                    cancel();
                    activeDisasters.remove("acidrain");
                    sender.sendMessage("☁ Кислотный дождь завершился!");
                    return;
                }

                int x = minX + random.nextInt(maxX - minX + 1);
                int z = minZ + random.nextInt(maxZ - minZ + 1);
                int y = world.getHighestBlockYAt(x, z);

                Location loc = new Location(world, x, y, z);
                Material target = world.getBlockAt(loc).getType();

                if (target.isSolid() && target != Material.BEDROCK) {
                    world.getBlockAt(loc).setType(Material.AIR);
                    world.spawnParticle(Particle.DRIPPING_LAVA, loc, 10, 0.3, 0.3, 0.3, 0.01);
                    world.playSound(loc, Sound.BLOCK_LAVA_EXTINGUISH, 0.5f, 1.5f);
                }

                y = world.getHighestBlockYAt(x, z);
                loc = new Location(world, x, y, z);
                target = world.getBlockAt(loc).getType();

                if (target.isSolid() && target != Material.BEDROCK) {
                    world.getBlockAt(loc).setType(Material.AIR);
                    world.spawnParticle(Particle.DRIPPING_LAVA, loc, 10, 0.3, 0.3, 0.3, 0.01);
                    world.playSound(loc, Sound.BLOCK_LAVA_EXTINGUISH, 0.5f, 1.5f);
                }

                if (elapsed % 40 == 0) {
                    for (Player p : world.getPlayers()) {
                        Location ploc = p.getLocation();
                        if (isInRegion(ploc, minX, maxX, minY, maxY, minZ, maxZ) && isUnderOpenSky(p)) {
                            p.damage(1.0);
                            p.spawnParticle(Particle.SMOKE, ploc.add(0, 1, 0), 10, 0.3, 0.3, 0.3, 0.01);
                        }
                    }
                }

                elapsed++;
            }
        };
        runnable.runTaskTimer(this, 0, 1);
        activeDisasters.put("acidrain", runnable);
        sender.sendMessage("☣ Кислотный дождь начался!");
    }

    private void startEarthquake(World world, CommandSender sender, int minX, int maxX, int minY, int maxY, int minZ, int maxZ, int duration) {
        Random random = new Random();
        BukkitRunnable runnable = new BukkitRunnable() {
            int tickCounter = 0;

            @Override
            public void run() {
                if (tickCounter >= duration * 20) {
                    cancel();
                    activeDisasters.remove("earthquake");
                    sender.sendMessage("☠ Катастрофа 'Землетрясение' завершена!");
                    return;
                }
                if (tickCounter % 20 == 0) {
                    for (Player p : world.getPlayers()) {
                        if (p.getGameMode() == GameMode.SURVIVAL) { // только выживание
                            Vector shake = new Vector(
                                    (Math.random() - 0.5) * 1,
                                    (Math.random() - 0.3) * 2,
                                    (Math.random() - 0.5) * 1
                            );
                            p.setVelocity(p.getVelocity().add(shake));
                            Location headLoc = p.getLocation().clone().add(0, 1.8, 0); // примерное положение головы
                            Material headBlock = headLoc.getBlock().getType();

                            if (shake.getY() > 0.3 && headBlock.isSolid()) {
                                p.damage(2.0); // наносим 1 сердце урона
                                p.spawnParticle(Particle.SWEEP_ATTACK, p.getLocation().add(0, 1, 0), 5);
                                p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.6f, 0.7f);
                            }
                        }
                    }
                }
                for (int i = 0; i < 11; i++) {
                    int x = minX + random.nextInt(maxX - minX + 1);
                    int z = minZ + random.nextInt(maxZ - minZ + 1);
                    int y = world.getHighestBlockYAt(x, z);
                    Location loc = new Location(world, x, y, z);
                    for (int p = 0; p < 40; p++) {
                        double offsetX = (Math.random() - 0.5) * 6;
                        double offsetZ = (Math.random() - 0.5) * 6;
                        Location particleLoc = loc.clone().add(offsetX, 0, offsetZ);
                        world.spawnParticle(Particle.BLOCK, particleLoc, 10, 0.3, 1.0, 0.3, Material.DIRT.createBlockData());
                        world.spawnParticle(Particle.LARGE_SMOKE, particleLoc, 2, 0.2, 0.5, 0.2, 0.01);
                    }
                    Material blockType = world.getBlockAt(loc).getType();

                    if (blockType.isSolid() && blockType != Material.BEDROCK) {
                        int deltaY = random.nextBoolean() ? 1 : -1;
                        Location target = loc.clone().add(0, deltaY, 0);
                        if (target.getY() > 0 && target.getY() < world.getMaxHeight() &&
                                world.getBlockAt(target).getType() == Material.AIR) {
                            world.getBlockAt(target).setType(blockType);
                            world.getBlockAt(loc).setType(Material.AIR);
                        }
                    }
                }
                if (Math.random() < 0.3) { // шанс ~30%, чтобы не звучало постоянно
                    Sound[] sounds = {
                            Sound.ENTITY_GENERIC_EXPLODE,
                            Sound.BLOCK_STONE_BREAK,
                            Sound.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR,
                            Sound.BLOCK_GRAVEL_BREAK,
                            Sound.AMBIENT_CAVE
                    };

                    Sound randomSound = sounds[(int) (Math.random() * sounds.length)];

                    float volume = 1.2f + (float) (Math.random() * 0.8); // от 1.2 до 2.0
                    float pitch = 0.6f + (float) (Math.random() * 0.6);  // от 0.6 до 1.2

                    int centerX = (minX + maxX) / 2;
                    int centerZ = (minZ + maxZ) / 2;

// Находим высоту поверхности (например, самая верхняя твердая точка)
                    int centerY = world.getHighestBlockYAt(centerX, centerZ);
                    Location epicenter = new Location(world, centerX + 0.5, centerY, centerZ + 0.5);

// Проигрываем звук землетрясения один раз для всего события
                    world.playSound(epicenter, randomSound, volume, pitch);
                }

                // Каждые 2 тиков — разрушение одного случайного блока
                if (tickCounter % 2 == 0) {
                    int rx = minX + random.nextInt(maxX - minX + 1);
                    int ry = minY + random.nextInt(maxY - minY + 1);
                    int rz = minZ + random.nextInt(maxZ - minZ + 1);
                    Location rLoc = new Location(world, rx, ry, rz);
                    Material rBlock = world.getBlockAt(rLoc).getType();
                    if (rBlock.isSolid() && rBlock != Material.BEDROCK) {
                        world.getBlockAt(rLoc).setType(Material.AIR);
                        world.spawnParticle(Particle.CLOUD, rLoc.add(0.5, 0.5, 0.5), 5, 0.3, 0.3, 0.3, 0.01);
                    }
                }
                tickCounter++;
            }
        };
        runnable.runTaskTimer(this, 0, 1);
        activeDisasters.put("earthquake", runnable);
        sender.sendMessage("☠ Катастрофа 'Землетрясение' началась!");
    }

    private void startMonsterStorm(World world, CommandSender sender,
                                   int minX, int maxX, int minY, int maxY, int minZ, int maxZ, int duration) {

        Random random = new Random();
        BukkitRunnable runnable = new BukkitRunnable() {
            int tickCounter = 0;

            @Override
            public void run() {
                if (tickCounter >= duration * 20) {
                    cancel();
                    activeDisasters.remove("monsterstorm");
                    sender.sendMessage("☠ Катастрофа 'Шторм монстров' завершена!");
                    return;
                }

                for (int i = 0; i < 5; i++) {
                    int x = minX + random.nextInt(maxX - minX + 1);
                    int z = minZ + random.nextInt(maxZ - minZ + 1);
                    int y = minY + random.nextInt(maxY - minY + 1);

                    Location loc = new Location(world, x, y, z);
                    world.spawnParticle(Particle.CLOUD, loc, 10, 0.5, 1, 0.5, 0.05);
                    world.playSound(loc, Sound.ENTITY_ENDER_DRAGON_FLAP, 0.3f, 1.0f);

                    if (random.nextDouble() < 0.01) {
                        int mobType = random.nextInt(4);
                        switch (mobType) {
                            case 0 -> world.spawnEntity(loc, EntityType.CREEPER);
                            case 1 -> world.spawnEntity(loc, EntityType.ZOMBIE);
                            case 2 -> world.spawnEntity(loc, EntityType.SKELETON);
                            case 3 -> world.spawnEntity(loc, EntityType.ENDERMAN);
                        }
                    }
                }

                tickCounter++;
            }
        };
        runnable.runTaskTimer(this, 0, 1);
        activeDisasters.put("monsterstorm", runnable);
        sender.sendMessage("☠ Катастрофа 'Шторм монстров' началась!");
    }

    private boolean isInRegion(Location loc, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        return loc.getBlockX() >= minX && loc.getBlockX() <= maxX &&
                loc.getBlockY() >= minY && loc.getBlockY() <= maxY &&
                loc.getBlockZ() >= minZ && loc.getBlockZ() <= maxZ;
    }

    private boolean isUnderOpenSky(Player p) {
        Location loc = p.getLocation();
        World world = p.getWorld();
        for (int y = loc.getBlockY() + 1; y < world.getMaxHeight(); y++) {
            if (!world.getBlockAt(loc.getBlockX(), y, loc.getBlockZ()).isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
