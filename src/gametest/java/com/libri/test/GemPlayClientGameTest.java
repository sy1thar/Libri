package com.libri.test;

import com.libri.gem.Gem;
import com.libri.gem.GemPerks;
import com.libri.gem.GemVeins;
import com.libri.gem.ModGems;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Function;

/** Stones that need a real player, a real world or time. Every failure is collected, so one run shows them all. */
public class GemPlayClientGameTest implements FabricClientGameTest {
    private final List<String> failures = new ArrayList<>();
    private ClientGameTestContext context;
    private TestServerContext server;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"play".equals(System.getProperty("libri.test.part"))) return;
        this.context = context;
        try (var world = context.worldBuilder().create()) {
            server = world.getServer();
            context.waitTicks(40);
            command("gamemode survival @a");
            command("difficulty normal");
            command("gamerule natural_health_regeneration false");
            command("fill -24 0 -24 24 0 24 stone");
            veins();
            voidQuartz();
            fluorite();
            iolite();
            heliodor();
            chrysoberyl();
            amber();
            aquamarine();
            tektite();
            nacre();
            moissanite();
            creepers();
            sodalite();
        }
        if (!failures.isEmpty()) throw new AssertionError(String.join("\n", failures));
    }

    private void veins() {
        for (var key : List.of(Level.NETHER, Level.END)) {
            String counts = server.computeOnServer(s -> {
                ServerLevel level = s.getLevel(key);
                var found = new TreeMap<String, Integer>();
                int start = key == Level.END ? 90 : 0, side = 12;
                for (int cx = start; cx < start + side; cx++) for (int cz = 0; cz < side; cz++) {
                    var chunk = level.getChunk(cx, cz);
                    for (BlockPos pos : BlockPos.betweenClosed(cx * 16, 0, cz * 16, cx * 16 + 15, 127, cz * 16 + 15)) {
                        var state = chunk.getBlockState(pos);
                        for (Gem gem : Gem.values()) {
                            if (!gem.fromSky() && state.is(ModGems.ore(gem))) {
                                found.merge(gem.id, 1, Integer::sum);
                                if (pos.getY() < gem.minY - 2 || pos.getY() > gem.maxY + 2) found.merge("WRONG HEIGHT " + gem.id, 1, Integer::sum);
                                if ((gem.host == Gem.Host.NETHER) != (key == Level.NETHER)) found.merge("WRONG WORLD " + gem.id, 1, Integer::sum);
                            }
                        }
                    }
                }
                return found.toString();
            });
            say(key.identifier() + " " + counts);
            expect(!counts.equals("{}") && !counts.contains("WRONG"), "ores of " + key.identifier() + ": " + counts);
        }
    }

    private void voidQuartz() {
        wear(Gem.VOID_QUARTZ);
        place(0.5, 1, 0.5);
        context.waitTicks(25);
        command("tp @a 0.5 -90 0.5");
        context.waitTicks(10);
        Vec3 now = position();
        expect(now.y > 0 && Math.abs(now.x - 0.5) < 2, "void quartz brings back: " + now);
        command("effect give @a instant_health 1 4");
    }

    private void fluorite() {
        wear(Gem.FLUORITE);
        place(10.5, 1, 10.5);
        context.waitTicks(70);
        place(-10.5, 1, -10.5);
        context.waitTicks(30);
        key(true);
        Vec3 now = position();
        expect(now.distanceTo(new Vec3(10.5, 1, 10.5)) < 1, "fluorite returns to the past place: " + now);
    }

    private void iolite() {
        wear(Gem.IOLITE);
        place(0.5, 1, 0.5);
        context.waitTicks(10);
        key(true);
        double top = 0;
        boolean flew = false;
        for (int i = 0; i < 20; i++) {
            context.waitTicks(1);
            top = Math.max(top, position().y);
            flew |= server.computeOnServer(s -> player(s).isFallFlying());
        }
        expect(flew && top > 5, "iolite takes off: " + flew + ", height " + top);
        place(0.5, 1, 0.5);
    }

    private void heliodor() {
        command("time set midnight");
        wear(Gem.HELIODOR);
        place(0.5, 1, 0.5);
        context.waitTicks(20);
        int light = light(new BlockPos(0, 2, 0));
        place(20.5, 1, 20.5);
        context.waitTicks(60);
        int left = light(new BlockPos(0, 2, 0)), here = light(new BlockPos(20, 2, 20));
        expect(light >= 12 && here >= 12 && left == 0, "heliodor: light " + light + ", after leaving " + left + ", in the new place " + here);
        command("time set noon");
    }

    private int light(BlockPos pos) {
        return context.computeOnClient(client -> client.level.getBrightness(LightLayer.BLOCK, pos));
    }

    private void chrysoberyl() {
        command("fill -5 1 4 5 7 12 stone");
        command("fill -4 2 7 -2 4 8 lava");
        command("fill 2 2 7 4 4 9 air");
        hold(Items.DIAMOND_PICKAXE, Gem.CHRYSOBERYL);
        command("tp @a 0.5 1 1.5 0 0");
        context.waitTicks(30);
        context.takeScreenshot("play_chrysoberyl");
        command("fill -5 1 4 5 7 12 air");
    }

    private void amber() {
        for (Gem gem : new Gem[] {null, Gem.AMBER}) { // the stone holds the place long after
            command("fill 3 1 -8 9 6 -2 stone");
            command("setblock 6 3 -5 sand");
            command("setblock 6 2 -6 water");
            hold(Items.DIAMOND_PICKAXE, gem);
            place(6.5, 7, -4.5);
            server.runOnServer(s -> player(s).gameMode.destroyBlock(new BlockPos(6, 2, -5)));
            context.waitTicks(50);
            String block = server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(6, 2, -5)).toString());
            expect(block.contains("minecraft:air") == (gem != null), "amber " + gem + ": " + block);
            command("fill 3 1 -8 9 6 -2 air");
            command("kill @e[type=item]");
        }
    }

    private void aquamarine() {
        command("fill 14 0 -20 16 0 20 water");
        command("fill 14 -1 -20 16 -1 20 stone");
        for (boolean stone : new boolean[] {true, false}) {
            wear(stone ? Gem.AQUAMARINE : null);
            command("tp @a 15.5 1 -23.5 0 0");
            context.waitTicks(5);
            context.getInput().holdKey(options -> options.keyUp);
            context.getInput().holdKey(options -> options.keySprint);
            double lowest = 9;
            int ticks = 0;
            for (; ticks < 220 && position().z < 15; ticks++) {
                context.waitTicks(1);
                if (position().z > -18) lowest = Math.min(lowest, position().y);
            }
            context.getInput().releaseKey(options -> options.keyUp);
            context.getInput().releaseKey(options -> options.keySprint);
            say("run over water, stone " + stone + ": lowest " + lowest + ", ticks " + ticks);
            expect(stone ? lowest > 0.8 : lowest < 0.8, "aquamarine " + stone + ": lowest " + lowest);
        }
        command("fill 14 0 -20 16 0 20 stone");
    }

    private void tektite() {
        double[] tops = new double[2];
        int[] times = new int[2];
        for (int i = 0; i < 2; i++) {
            wear(i == 0 ? null : Gem.TEKTITE);
            place(0.5, 1, 0.5);
            context.waitTicks(10);
            context.getInput().holdKeyFor(options -> options.keyJump, 1);
            do {
                context.waitTicks(1);
                tops[i] = Math.max(tops[i], position().y - 1);
                times[i]++;
            } while (times[i] < 3 || position().y > 1.01 && times[i] < 100);
        }
        float health = server.computeOnServer(s -> player(s).getHealth());
        say("jump " + tops[0] + " in " + times[0] + " ticks, with tektite " + tops[1] + " in " + times[1] + ", health " + health);
        expect(tops[1] > tops[0] * 1.6 && times[1] > times[0] * 1.5 && health == 20, "tektite jumps");
    }

    private void nacre() {
        hold(Items.DIAMOND_PICKAXE, Gem.NACRE);
        command("enchant @a mending");
        place(0.5, 1, 0.5);
        command("summon experience_orb 0.5 1 0.5 {Value:20}");
        context.waitTicks(30);
        int reserve = server.computeOnServer(s -> player(s).getMainHandItem().getOrDefault(ModGems.RESERVE, 0));
        expect(reserve == 40, "nacre keeps repair from experience: " + reserve);
    }

    /** With real minds: the maddened one must attack, and the other must answer. */
    private void moissanite() {
        command("time set midnight");
        hold(Items.WOODEN_SWORD, Gem.MOISSANITE);
        place(0.5, 1, 0.5);
        command("summon husk 2.5 1 0.5 {Tags:[a]}");
        command("summon husk 3.5 1 1.5 {Tags:[b],Health:20f}");
        context.waitTicks(20);
        server.runOnServer(s -> {
            var husks = s.overworld().getEntities(EntityTypes.HUSK, husk -> husk.entityTags().contains("a"));
            husks.getFirst().hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player(s)), 1);
        });
        place(-12.5, 1, -12.5);
        context.waitTicks(80);
        Function<String, Float> health = tag -> server.computeOnServer(s -> s.overworld().getEntities(EntityTypes.HUSK, husk -> husk.entityTags().contains(tag)).stream().map(husk -> husk.getHealth()).findFirst().orElse(0f));
        float a = health.apply("a"), b = health.apply("b");
        say("maddened husk " + a + ", its victim " + b);
        expect(b < 20, "the maddened husk must hurt the other: " + b);
        command("kill @e[type=husk]");
        command("effect give @a instant_health 1 4");
    }

    private void creepers() {
        command("time set noon");
        double[] distances = new double[2];
        for (int i = 0; i < 2; i++) {
            wear(i == 0 ? Gem.CHRYSOBERYL : null);
            place(0.5, 1, 0.5);
            context.waitTicks(5);
            command("summon creeper 5.5 1 0.5");
            context.waitTicks(i == 0 ? 120 : 35);
            distances[i] = server.computeOnServer(s -> {
                List<? extends Creeper> creepers = s.overworld().getEntities(EntityTypes.CREEPER, Creeper::isAlive);
                return creepers.isEmpty() ? 0 : (double) creepers.getFirst().distanceTo(player(s));
            });
            command("kill @e[type=creeper]");
        }
        say("creeper keeps " + distances[0] + " blocks, without the stone " + distances[1]);
        expect(distances[0] > 5 && distances[1] < 4, "creepers: " + distances[0] + " " + distances[1]);
    }

    private void sodalite() {
        command("weather rain");
        wear(Gem.SODALITE);
        hold(Items.DIAMOND_SWORD, Gem.SODALITE);
        place(0.5, 1, 0.5);
        context.waitTicks(120);
        server.runOnServer(s -> player(s).setHealth(10));
        command("summon husk 2.5 1 0.5 {NoAI:1b,Tags:[a]}");
        command("summon husk 4.5 1 0.5 {NoAI:1b,Tags:[b]}");
        context.waitTicks(81);
        float health = server.computeOnServer(s -> player(s).getHealth());
        float second = server.computeOnServer(s -> {
            s.overworld().getEntities(EntityTypes.HUSK, husk -> husk.entityTags().contains("a")).getFirst().hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player(s)), 4);
            return s.overworld().getEntities(EntityTypes.HUSK, husk -> husk.entityTags().contains("b")).getFirst().getHealth();
        });
        expect(health >= 11.9 && health <= 13 && second < 19, "sodalite in the rain: health " + health + ", the second enemy " + second);
        command("kill @e[type=husk]");
        command("weather clear");
        command("effect give @a instant_health 1 4");
    }

    // ---- helpers ----

    private static ServerPlayer player(net.minecraft.server.MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private Vec3 position() {
        return server.computeOnServer(s -> player(s).position());
    }

    private void command(String command) {
        server.runCommand(command);
    }

    private void place(double x, double y, double z) {
        command("tp @a " + x + " " + y + " " + z + " 0 0");
        context.waitTicks(2);
    }

    private void key(boolean shift) {
        if (shift) context.getInput().holdKey(options -> options.keyShift);
        context.waitTicks(2);
        context.getInput().pressKey(InputConstants.KEY_R);
        context.waitTicks(1);
        if (shift) context.getInput().releaseKey(options -> options.keyShift);
        context.waitTicks(1);
    }

    private static ItemStack gear(Item item, Gem gem) {
        return gem == null ? new ItemStack(item) : GemGameTests.gear(item, ModGems.cut(gem));
    }

    private void wear(Gem gem) {
        server.runOnServer(s -> player(s).setItemSlot(EquipmentSlot.CHEST, gear(Items.ELYTRA, gem)));
        context.waitTicks(3);
    }

    private void hold(Item item, Gem gem) {
        server.runOnServer(s -> player(s).getInventory().setItem(player(s).getInventory().getSelectedSlot(), gear(item, gem)));
        context.waitTicks(3);
    }

    private static void say(String text) {
        System.out.println("[libri-test] " + text);
    }

    private void expect(boolean condition, String message) {
        if (!condition) failures.add(message);
        if (!condition) say("FAILED " + message);
    }
}
