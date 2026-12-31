package com.example.neurocanvas.port.modules.misc;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;

/** Settings-only module holding interface preferences such as the menu view. */
public final class InterfaceModule extends Module {
    private final Setting view;

    public InterfaceModule() {
        super("interface", "Interface", "Настройки вида интерфейса.", Category.MISC);
        view = add(Setting.choice("View", "Panels", "Panels", "Window"));
    }

    /** True when the classic window menu should open instead of the Meteor-style panels. */
    public boolean windowView() {
        return "Window".equals(view.choice());
    }
}
