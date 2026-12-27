package com.example.divinekatana;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class DivineKatanaClient implements ClientModInitializer {
    private KeyBinding angelKey;
    private KeyBinding demonKey;
    private KeyBinding archangelKey;
    private KeyBinding pulseKey;
    private KeyBinding offKey;

    @Override
    public void onInitializeClient() {
        angelKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.divinekatana.angel", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.category.divinekatana"));
        demonKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.divinekatana.demon", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.category.divinekatana"));
        archangelKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.divinekatana.archangel", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.category.divinekatana"));
        pulseKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.divinekatana.pulse", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.category.divinekatana"));
        offKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.divinekatana.off", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.category.divinekatana"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.getNetworkHandler() == null) return;
            while (angelKey.wasPressed()) client.getNetworkHandler().sendChatCommand("divine angel");
            while (demonKey.wasPressed()) client.getNetworkHandler().sendChatCommand("divine demon");
            while (archangelKey.wasPressed()) client.getNetworkHandler().sendChatCommand("divine archangel");
            while (pulseKey.wasPressed()) client.getNetworkHandler().sendChatCommand("divine pulse");
            while (offKey.wasPressed()) client.getNetworkHandler().sendChatCommand("divine off");
        });
    }
}
