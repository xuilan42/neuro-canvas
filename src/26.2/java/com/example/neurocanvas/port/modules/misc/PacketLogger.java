package com.example.neurocanvas.port.modules.misc;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;

/** Dev tool logging sent and received packet class names into a ring buffer and optionally a file. */
public final class PacketLogger extends Module {
    private static volatile PacketLogger active;

    private final Setting outgoing;
    private final Setting incoming;
    private final Setting toFile;
    private final Setting maxEntries;
    private final Deque<String> entries = new ArrayDeque<>();

    public PacketLogger() {
        super("packetlogger", "PacketLogger", "Dev tool logging sent and received packet class names.", Category.MISC);
        outgoing = add(Setting.bool("Outgoing", true));
        incoming = add(Setting.bool("Incoming", true));
        toFile = add(Setting.bool("ToFile", false));
        maxEntries = add(Setting.number("MaxEntries", 500.0, 50.0, 5000.0));
    }

    @Override
    protected void onEnable() {
        active = this;
        entries.clear();
    }

    @Override
    protected void onDisable() {
        if (active == this) {
            active = null;
        }
    }

    public static void logOutgoing(Packet<?> packet) {
        PacketLogger module = active;
        if (module != null && module.enabled() && module.outgoing.bool()) {
            module.record("C2S " + packet.getClass().getSimpleName());
        }
    }

    public static void logIncoming(Packet<?> packet) {
        PacketLogger module = active;
        if (module != null && module.enabled() && module.incoming.bool()) {
            module.record("S2C " + packet.getClass().getSimpleName());
        }
    }

    public List<String> snapshot() {
        return new ArrayList<>(entries);
    }

    private void record(String line) {
        int limit = (int) maxEntries.number();
        while (entries.size() >= limit) {
            entries.pollFirst();
        }
        entries.addLast(line);
        if (toFile.bool()) {
            Path file = Path.of(Minecraft.getInstance().gameDirectory.getAbsolutePath(), "neurocanvas", "packets.log");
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
