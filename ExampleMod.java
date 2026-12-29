package com.example.examplemod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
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
        else say(p, "Я слышу тебя, но такого желания не понимаю.");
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
