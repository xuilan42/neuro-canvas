package com.example.neurocanvas.port.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.example.neurocanvas.port.modules.combat.AntiHunger;
import com.example.neurocanvas.port.modules.combat.AutoArmor;
import com.example.neurocanvas.port.modules.misc.AutoTool;
import com.example.neurocanvas.port.modules.movement.NoFall;
import com.example.neurocanvas.port.modules.movement.Scaffold;
import com.example.neurocanvas.port.modules.render.FullBright;
import com.example.neurocanvas.port.modules.render.OreEsp;
import com.example.neurocanvas.port.modules.render.XRay;
import java.util.List;
import org.junit.jupiter.api.Test;

class ModuleCategoryTest {
    @Test
    void playerContainsPlayerProtectionAndInventoryModules() {
        for (Module module : List.of(new AntiHunger(), new AutoArmor(), new NoFall())) {
            assertEquals(Category.PLAYER, module.category(), module.name());
        }
    }

    @Test
    void worldContainsBlockInteractionAndVisibilityModules() {
        for (Module module : List.of(new Scaffold(), new AutoTool(), new OreEsp(), new XRay(), new FullBright())) {
            assertEquals(Category.WORLD, module.category(), module.name());
        }
    }
}
