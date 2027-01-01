package com.example.examplemod;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.SystemMessageReceivedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;
import org.vosk.Model;
import org.vosk.Recognizer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.TargetDataLine;

public class GodVoice {
    private static KeyMapping talk;
    private static Model model;
    private static volatile boolean held;
    private static volatile boolean busy;
    private static volatile boolean always;
    private static KeyMapping listenAll;

    static void init() {
        talk = new KeyMapping("Говорить с Богом", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, KeyMapping.Category.MISC);
        listenAll = new KeyMapping("Бог слушает постоянно (вкл/выкл)", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, KeyMapping.Category.MISC);
        RegisterKeyMappingsEvent.BUS.addListener(event -> {
            event.register(talk);
            event.register(listenAll);
        });
        // У бога свой записанный голос: имя звука считается по тексту фразы
        SystemMessageReceivedEvent.BUS.addListener(event -> {
            String text = event.getMessage().getString();
            if (!text.contains("[Бог]")) return;
            String words = text.substring(text.indexOf(']') + 1).trim().replaceAll("§.", "").trim();
            SoundEvent sound = SoundEvent.createVariableRangeEvent(
                    Identifier.fromNamespaceAndPath("examplemod", Integer.toHexString(words.hashCode())));
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0f, 1.0f));
        });
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
            Minecraft client = Minecraft.getInstance();
            held = talk.isDown();
            while (listenAll.consumeClick()) {
                always = !always;
                show(client, always ? "Бог теперь слышит тебя всегда" : "Постоянная прослушка выключена");
            }
            if ((held || always) && !busy && client.player != null) {
                busy = true;
                new Thread(() -> listen(client), "god-voice").start();
            }
        });
    }

    private static void listen(Minecraft client) {
        try {
            if (model == null) {
                model = new Model(FMLPaths.CONFIGDIR.get().resolve("god-model").toString());
            }
            AudioFormat format = new AudioFormat(16000, 16, 1, true, false);
            try (TargetDataLine mic = AudioSystem.getTargetDataLine(format);
                 Recognizer rec = new Recognizer(model, 16000)) {
                mic.open(format);
                mic.start();
                show(client, "Бог слушает...");
                byte[] buffer = new byte[3200];
                StringBuilder heard = new StringBuilder();
                while ((held || always) && client.player != null) {
                    int n = mic.read(buffer, 0, buffer.length);
                    if (!rec.acceptWaveForm(buffer, n)) continue;
                    String part = textOf(rec.getResult());
                    if (!always) heard.append(' ').append(part);
                    // В постоянном режиме в чат уходят только обращения к богу
                    else if (part.contains("бог") || part.contains("боже")) send(client, part);
                }
                heard.append(' ').append(textOf(rec.getFinalResult()));
                String phrase = heard.toString().trim();
                // Всё сказанное при зажатой клавише адресовано богу
                if (!phrase.isEmpty()) send(client, "Боже, " + phrase);
            }
        } catch (Throwable e) {
            e.printStackTrace();
            show(client, "Ошибка голоса: " + e.getMessage());
        } finally {
            busy = false;
        }
    }

    private static void send(Minecraft client, String text) {
        String message = text.length() > 256 ? text.substring(0, 256) : text;
        client.execute(() -> {
            if (client.player != null) client.player.connection.sendChat(message);
        });
    }

    private static String textOf(String json) {
        return JsonParser.parseString(json).getAsJsonObject().get("text").getAsString();
    }

    private static void show(Minecraft client, String text) {
        client.execute(() -> {
            if (client.player != null) client.player.displayClientMessage(Component.literal(text), true);
        });
    }
}
