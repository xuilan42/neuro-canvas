package com.example.neurocanvas.port.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModuleManagerTest {
    private record Signal(int value) {
    }

    private static final class SampleModule extends Module {
        final Setting count = add(Setting.number("Count", 3.0, 0.0, 10.0));
        final Setting flagged = add(Setting.bool("Flagged", false));
        final Setting mode = add(Setting.choice("Mode", "Alpha", "Alpha", "Beta"));
        final Setting color = add(Setting.color("Color", 0xFF112233));
        final List<Integer> signals = new ArrayList<>();
        double observedCountOnEnable = Double.NaN;

        SampleModule() {
            super("sample", "Sample", "test module", Category.MISC);
        }

        @Override
        protected void onEnable() {
            observedCountOnEnable = count.number();
            listen(Signal.class, signal -> signals.add(signal.value()));
        }
    }

    @Test
    void eventsFlowOnlyWhileModuleIsEnabled(@TempDir Path dir) {
        ModuleManager manager = new ModuleManager(dir);
        SampleModule module = new SampleModule();
        manager.register(module);

        manager.eventBus().post(new Signal(1));
        assertTrue(module.signals.isEmpty());

        module.setEnabled(true);
        manager.eventBus().post(new Signal(2));
        module.setEnabled(false);
        manager.eventBus().post(new Signal(3));

        assertEquals(List.of(2), module.signals);
    }

    @Test
    void configRoundTripsModuleStateAndSettings(@TempDir Path dir) throws Exception {
        ModuleManager first = new ModuleManager(dir);
        SampleModule original = new SampleModule();
        first.register(original);
        original.count.number(7.5);
        original.flagged.bool(true);
        original.mode.choice("Beta");
        original.color.color(0xFFAABBCC);
        original.setKeybind(82);
        original.setEnabled(true);
        first.save();

        ModuleManager second = new ModuleManager(dir);
        SampleModule restored = new SampleModule();
        second.register(restored);
        second.load();

        assertEquals(7.5, restored.count.number());
        assertTrue(restored.flagged.bool());
        assertEquals("Beta", restored.mode.choice());
        assertEquals(0xFFAABBCC, restored.color.color());
        assertEquals(82, restored.keybind());
        assertTrue(restored.enabled());
        assertEquals(7.5, restored.observedCountOnEnable);
    }

    @Test
    void malformedConfigThrowsIOException(@TempDir Path dir) throws Exception {
        Path config = dir.resolve("neurocanvas").resolve("modules-26.2.json");
        Files.createDirectories(config.getParent());
        Files.writeString(config, "{not valid json", StandardCharsets.UTF_8);

        ModuleManager manager = new ModuleManager(dir);
        manager.register(new SampleModule());
        assertThrows(IOException.class, manager::load);
    }

    @Test
    void duplicateModuleIdsRejected(@TempDir Path dir) {
        ModuleManager manager = new ModuleManager(dir);
        manager.register(new SampleModule());
        assertThrows(IllegalArgumentException.class, () -> manager.register(new SampleModule()));
    }
}
