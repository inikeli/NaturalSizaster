package com.nikita.naturaldisaster;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.bukkit.entity.*;
import java.util.Random;

public class Main extends JavaPlugin {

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

                World world;
                if (sender instanceof Player) {
                    world = ((Player) sender).getWorld();
                } else {
                    world = Bukkit.getWorlds().get(0);
                }

                int minX = Math.min(x1, x2);
                int maxX = Math.max(x1, x2);
                int minY = Math.min(y1, y2);
                int maxY = Math.max(y1, y2);
                int minZ = Math.min(z1, z2);
                int maxZ = Math.max(z1, z2);

                if (type.equals("thunder")) {
                    startThunder(world, sender, minX, maxX, minY, maxY, minZ, maxZ, duration);
                } else if (type.equals("acidrain")) {
                    startAcidRain(world, sender, minX, maxX, minY, maxY, minZ, maxZ, duration);
                } else if (type.equals("monsterstorm")) {
                    startMonsterStorm(world, sender, minX, maxX, minY, maxY, minZ, maxZ, duration);
                } else if (type.equals("earthquake")){
                    startEarthQacke(world, sender, minX, maxX, minY, maxY, minZ, maxZ, duration);
                } else {
                    sender.sendMessage("Неизвестный тип катастрофы!");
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

        new BukkitRunnable() {
            int elapsed = 0;

            @Override
            public void run() {
                if (elapsed >= duration) {
                    cancel();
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
        }.runTaskTimer(this, 0, 10);

        sender.sendMessage("⚡ Гроза началась!");
    }

    private void startAcidRain(World world, CommandSender sender,
                               int minX, int maxX, int minY, int maxY, int minZ, int maxZ, int duration) {

        Random random = new Random();

        // Включаем визуальный дождь
        world.setStorm(true);
        world.setThundering(false);

        new BukkitRunnable() {
            int elapsed = 0;

            @Override
            public void run() {
                if (elapsed >= duration * 20) {
                    world.setStorm(false);
                    cancel();
                    sender.sendMessage("☁ Кислотный дождь завершился!");
                    return;
                }

                // Разрушаем случайный верхний блок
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

                // Каждые 2 секунды — наносим урон игрокам под открытым небом
                if (elapsed % 40 == 0) {
                    for (Player p : world.getPlayers()) {
                        Location ploc = p.getLocation();
                        if (isInRegion(ploc, minX, maxX, minY, maxY, minZ, maxZ)) {
                            if (isUnderOpenSky(p)) {
                                p.damage(1.0); // 0.5 сердечка
                                p.spawnParticle(Particle.SMOKE, ploc.add(0, 1, 0), 10, 0.3, 0.3, 0.3, 0.01);
                            }
                        }
                    }
                }

                elapsed += 1;
            }
        }.runTaskTimer(this, 0, 1); // каждую секунду

        sender.sendMessage("☣ Кислотный дождь начался!");
    }

    private void startEarthQacke(World world, CommandSender sender, int minX, int maxX, int minY, int maxY, int minZ, int maxZ, int duration) {
        Random random = new Random();
        new BukkitRunnable(){
            int tickCounter = 0;

            @Override
            public void run() {
                if (tickCounter >= duration * 20) { // duration в секундах
                    cancel();
                    sender.sendMessage("☠ Катастрофа 'Землетрясение' завершена!");
                    return;
                }
                if (tickCounter % 20 == 0){
                    for (Player p : world.getPlayers()) {
                        Vector shake = new Vector(
                                (Math.random() - 0.5) * 1, // боковое движение
                                (Math.random() - 0.3) * 1, // вверх/вниз
                                (Math.random() - 0.5) * 1
                        );
                        p.setVelocity(p.getVelocity().add(shake));

                    }
                }
                tickCounter++;
            }
        }.runTaskTimer(this, 0, 1); // каждый тик (20 тиков = 1 секунда)
        sender.sendMessage("☠ Катастрофа 'Землетрясение' началась!");
    }

    private void startMonsterStorm(World world, CommandSender sender,
                                   int minX, int maxX, int minY, int maxY, int minZ, int maxZ, int duration) {

        Random random = new Random();

        new BukkitRunnable() {
            int tickCounter = 0;

            @Override
            public void run() {
                if (tickCounter >= duration * 20) { // duration в секундах
                    cancel();
                    sender.sendMessage("☠ Катастрофа 'Шторм монстров' завершена!");
                    return;
                }

                // Каждый тик спавним частицы вихря и звуки
                for (int i = 0; i < 5; i++) {
                    int x = minX + random.nextInt(maxX - minX + 1);
                    int z = minZ + random.nextInt(maxZ - minZ + 1);
                    int y = minY + random.nextInt(maxY - minY + 1);

                    Location loc = new Location(world, x, y, z);

                    // Вихрь: частицы и звук
                    world.spawnParticle(Particle.CLOUD, loc, 10, 0.5, 1, 0.5, 0.05);
                    world.playSound(loc, Sound.ENTITY_ENDER_DRAGON_FLAP, 0.3f, 1.0f);

                    // 10% шанс заспавнить монстра на этой позиции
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
        }.runTaskTimer(this, 0, 1); // каждый тик (20 тиков = 1 секунда)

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
                return false; // над головой есть блок
            }
        }
        return true; // небо открыто
    }
}
