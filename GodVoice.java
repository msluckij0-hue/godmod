package com.example.examplemod;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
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

    static void init() {
        talk = new KeyMapping("Говорить с Богом", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, KeyMapping.Category.MISC);
        RegisterKeyMappingsEvent.BUS.addListener(event -> event.register(talk));
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
            Minecraft client = Minecraft.getInstance();
            held = talk.isDown();
            if (held && !busy && client.player != null) {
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
                while (held) {
                    int n = mic.read(buffer, 0, buffer.length);
                    if (rec.acceptWaveForm(buffer, n)) heard.append(' ').append(textOf(rec.getResult()));
                }
                heard.append(' ').append(textOf(rec.getFinalResult()));
                String phrase = heard.toString().trim();
                if (!phrase.isEmpty()) {
                    // Всё сказанное при зажатой клавише адресовано богу
                    String full = "Боже, " + phrase;
                    String message = full.length() > 256 ? full.substring(0, 256) : full;
                    client.execute(() -> {
                        if (client.player != null) client.player.connection.sendChat(message);
                    });
                }
            }
        } catch (Throwable e) {
            e.printStackTrace();
            show(client, "Ошибка голоса: " + e.getMessage());
        } finally {
            busy = false;
        }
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
