package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.Packet;

/** Dev tool logging sent and received packet class names into a ring buffer and optionally a file. */
public final class PacketLogger extends Module {
    private static volatile PacketLogger active;

    private final Setting outgoing = add(Setting.bool("Исходящие", true));
    private final Setting incoming = add(Setting.bool("Входящие", true));
    private final Setting toFile = add(Setting.bool("В файл", false));
    private final Setting maxEntries = add(Setting.number("Макс. записей", 50, 5000, 500));

    private final Deque<String> entries = new ArrayDeque<>();

    public PacketLogger() {
        super("PacketLogger", Category.MISC, "Dev-инструмент: логирует классы отправленных и полученных пакетов", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        active = enabled ? this : (active == this ? null : active);
    }

    public static void logOutgoing(Packet<?> packet) {
        PacketLogger module = active;
        if (module != null && module.enabled && module.outgoing.on()) {
            module.record("C2S " + packet.getClass().getSimpleName());
        }
    }

    public static void logIncoming(Packet<?> packet) {
        PacketLogger module = active;
        if (module != null && module.enabled && module.incoming.on()) {
            module.record("S2C " + packet.getClass().getSimpleName());
        }
    }

    public List<String> snapshot() {
        return new ArrayList<>(entries);
    }

    private void record(String line) {
        int limit = (int) maxEntries.value;
        while (entries.size() >= limit) {
            entries.pollFirst();
        }
        entries.addLast(line);
        if (toFile.on()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            Path file = Path.of(mc.runDirectory.getAbsolutePath(), "neurocanvas", "packets.log");
            try {
                Files.createDirectories(file.getParent());
                Files.writeString(file, line + System.lineSeparator(), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException ignored) {
                // Logging must never break the network thread.
            }
        }
    }
}
