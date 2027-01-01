package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod("examplemod")
public class ExampleMod {
    // Обида бога на каждого игрока: 0 = всё хорошо
    private final Map<UUID, Integer> anger = new HashMap<>();

    public ExampleMod() {
        ServerChatEvent.BUS.addListener(event -> {
            String text = event.getRawText().toLowerCase().replace('ё', 'е');
            // Бог отзывается, только если к нему обратились
            if (has(text, "бог", "боже")) answer(event.getPlayer(), text);
        });
        if (FMLEnvironment.dist == Dist.CLIENT) GodVoice.init();
    }

    private void answer(ServerPlayer p, String t) {
        showBody(p);
        UUID id = p.getUUID();
        int level = anger.getOrDefault(id, 0);

        if (has(t, "дурак", "тупой", "тупица", "идиот", "дебил", "лох", "урод", "козел", "отстой", "заткнис")) {
            anger.put(id, level + 1);
            punish(p, level + 1);
            return;
        }
        if (has(t, "прости", "извини")) {
            anger.put(id, Math.max(0, level - 1));
            say(p, level > 1 ? "Хм. Извинись ещё раз, да поискреннее." : "Ладно, прощаю тебя, смертный.");
            return;
        }
        if (level > 0) {
            say(p, "Я на тебя обижен. Сначала извинись.");
            return;
        }
        if (has(t, "быстро", "живо", "я приказываю", "должен")) {
            say(p, "Приказываешь? МНЕ? Ну держи свой подарок.");
            give(p, Items.DIRT, 64);
            p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 300, 2));
            return;
        }

        ServerLevel w = p.level();
        boolean done = false;

        // Убивать
        if (has(t, "убей", "убить", "уничтож")) {
            var mobs = w.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32));
            mobs.forEach(m -> m.kill(w));
            say(p, mobs.isEmpty() ? "Вокруг некого убивать." : "Все вокруг повержены.");
            return;
        }

        // Строить
        if (has(t, "строй", "сделай", "создай")) {
            BlockPos base = p.blockPosition().offset(4, 0, -2);
            if (has(t, "дом")) { house(w, base); done = true; }
            if (has(t, "башн")) { tower(w, base.offset(0, 0, 8)); done = true; }
            if (has(t, "стен")) { fill(w, base.offset(-1, 0, -4), 1, 4, 13, Blocks.STONE_BRICKS); done = true; }
            if (has(t, "бассейн")) { fill(w, base.offset(0, -2, -8), 5, 2, 5, Blocks.WATER); done = true; }
        }

        // Призывать
        int count = has(t, "много") ? 8 : 1;
        if (has(t, "коров")) done = summon(w, p, EntityType.COW, count);
        if (has(t, "свин")) done = summon(w, p, EntityType.PIG, count);
        if (has(t, "овц", "овеч")) done = summon(w, p, EntityType.SHEEP, count);
        if (has(t, "куриц")) done = summon(w, p, EntityType.CHICKEN, count);
        if (has(t, "волк", "собак")) done = summon(w, p, EntityType.WOLF, count);
        if (has(t, "кошк", "котик", "кота")) done = summon(w, p, EntityType.CAT, count);
        if (has(t, "лошад", "конь", "коня")) done = summon(w, p, EntityType.HORSE, count);
        if (has(t, "голем")) done = summon(w, p, EntityType.IRON_GOLEM, count);
        if (has(t, "жител")) done = summon(w, p, EntityType.VILLAGER, count);
        if (has(t, "зомби")) done = summon(w, p, EntityType.ZOMBIE, count);
        if (has(t, "скелет")) done = summon(w, p, EntityType.SKELETON, count);
        if (has(t, "крипер")) done = summon(w, p, EntityType.CREEPER, count);

        if (has(t, "гроз", "молни")) { w.setWeatherParameters(0, 6000, true, true); done = true; }
        else if (has(t, "дожд")) { w.setWeatherParameters(0, 6000, true, false); done = true; }
        else if (has(t, "солнц", "ясн")) { w.setWeatherParameters(12000, 0, false, false); done = true; }

        if (has(t, "ночь")) { w.setDayTime(13000); done = true; }
        else if (has(t, "день", "утро")) { w.setDayTime(1000); done = true; }

        if (has(t, "золот")) { give(p, Items.GOLD_INGOT, 16); done = true; }
        if (has(t, "алмаз")) { give(p, Items.DIAMOND, 3); done = true; }
        if (has(t, "желез")) { give(p, Items.IRON_INGOT, 16); done = true; }
        if (has(t, "меч")) { give(p, Items.DIAMOND_SWORD, 1); done = true; }
        if (has(t, "еда", "еду", "покорми", "кушать")) { give(p, Items.COOKED_BEEF, 16); done = true; }
        if (has(t, "лечи", "здоров")) { p.setHealth(p.getMaxHealth()); done = true; }
        if (has(t, "монстр", "мобов")) {
            w.getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(32))
             .forEach(e -> e.discard());
            done = true;
        }

        if (done) say(p, has(t, "пожалуйста") ? "С радостью, вежливый смертный." : "Да будет так.");
        else surprise(p, t);
    }

    private void punish(ServerPlayer p, int level) {
        ServerLevel w = p.level();
        say(p, level == 1 ? "Как ты меня назвал?!" : "Ты испытываешь моё терпение!");
        var bolt = EntityType.LIGHTNING_BOLT.create(w, EntitySpawnReason.EVENT);
        if (bolt != null) {
            bolt.snapTo(p.getX(), p.getY(), p.getZ());
            w.addFreshEntity(bolt);
        }
        if (level >= 2) {
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200));
            for (int i = 0; i < level + 1; i++) {
                var z = EntityType.ZOMBIE.create(w, EntitySpawnReason.EVENT);
                if (z == null) continue;
                z.snapTo(p.getX() + i - 1, p.getY(), p.getZ() + 3, 0, 0);
                w.addFreshEntity(z);
            }
        }
    }

    private static void showBody(ServerPlayer p) {
        ServerLevel w = p.level();
        w.getEntitiesOfClass(ArmorStand.class, p.getBoundingBox().inflate(64),
                a -> a.getCustomName() != null && a.getCustomName().getString().equals("§6§lБог"))
         .forEach(a -> a.discard());
        var god = EntityType.ARMOR_STAND.spawn(w, p.blockPosition().relative(p.getDirection(), 3), EntitySpawnReason.COMMAND);
        if (god == null) return;
        god.snapTo(god.getX(), god.getY(), god.getZ(), p.getYRot() + 180, 0);
        god.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.PLAYER_HEAD));
        god.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
        god.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.GOLDEN_LEGGINGS));
        god.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
        god.setCustomName(Component.literal("§6§lБог"));
        god.setCustomNameVisible(true);
        god.setGlowingTag(true);
        god.setInvulnerable(true);
        god.setNoGravity(true);
    }

    // Фантазия бога на непонятные просьбы
    private static void surprise(ServerPlayer p, String t) {
        ServerLevel w = p.level();
        BlockPos b = p.blockPosition().offset(5, 0, 0);
        if (has(t, "ананас")) {
            fill(w, b, 3, 5, 3, Blocks.YELLOW_WOOL);
            fill(w, b.offset(1, 5, 1), 1, 3, 1, Blocks.GREEN_WOOL);
            fill(w, b.offset(0, 5, 1), 3, 1, 1, Blocks.GREEN_WOOL);
            fill(w, b.offset(1, 5, 0), 1, 1, 3, Blocks.GREEN_WOOL);
            say(p, "Настоящих ананасов не завёз. Держи памятник ананасу.");
            return;
        }
        Block[] wool = {Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.PINK_WOOL, Blocks.LIME_WOOL, Blocks.PURPLE_WOOL};
        Block color = wool[p.getRandom().nextInt(wool.length)];
        switch (p.getRandom().nextInt(4)) {
            case 0 -> { house(w, b); say(p, "Не понял, поэтому вот тебе дом."); }
            case 1 -> { fill(w, b, 3, 3, 3, color); say(p, "Это оно. Не спорь, я бог."); }
            case 2 -> { give(p, Items.PUFFERFISH, 5); say(p, "Наверное, ты хотел рыбу фугу."); }
            default -> { summon(w, p, EntityType.CHICKEN, 6); say(p, "Что бы это ни было, вот тебе куры."); }
        }
    }

    private static boolean summon(ServerLevel w, ServerPlayer p, EntityType<?> type, int count) {
        for (int i = 0; i < count; i++) {
            type.spawn(w, p.blockPosition().offset(3, 0, i - count / 2), EntitySpawnReason.COMMAND);
        }
        return true;
    }

    private static void fill(ServerLevel w, BlockPos from, int dx, int dy, int dz, Block block) {
        for (int x = 0; x < dx; x++)
            for (int y = 0; y < dy; y++)
                for (int z = 0; z < dz; z++)
                    w.setBlockAndUpdate(from.offset(x, y, z), block.defaultBlockState());
    }

    private static void house(ServerLevel w, BlockPos b) {
        fill(w, b.below(), 5, 1, 5, Blocks.COBBLESTONE);
        fill(w, b, 5, 4, 5, Blocks.OAK_PLANKS);
        fill(w, b.offset(1, 0, 1), 3, 3, 3, Blocks.AIR);
        fill(w, b.offset(0, 0, 2), 1, 2, 1, Blocks.AIR); // вход
        fill(w, b.offset(2, 1, 0), 1, 1, 1, Blocks.GLASS);
        fill(w, b.offset(2, 1, 4), 1, 1, 1, Blocks.GLASS);
        fill(w, b.offset(2, 0, 2), 1, 1, 1, Blocks.TORCH);
    }

    private static void tower(ServerLevel w, BlockPos b) {
        fill(w, b, 3, 12, 3, Blocks.STONE_BRICKS);
        fill(w, b.offset(1, 12, 1), 1, 1, 1, Blocks.GLOWSTONE);
    }

    private static boolean has(String text, String... words) {
        for (String word : words) if (text.contains(word)) return true;
        return false;
    }

    private static void give(ServerPlayer p, Item item, int count) {
        p.getInventory().placeItemBackInInventory(new ItemStack(item, count));
    }

    private static void say(ServerPlayer p, String words) {
        p.sendSystemMessage(Component.literal("§6[Бог] §f" + words));
    }
}
