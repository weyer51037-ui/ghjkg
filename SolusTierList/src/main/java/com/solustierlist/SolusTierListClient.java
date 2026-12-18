package com.solustierlist;

import com.solustierlist.gui.AdminPanelScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SolusTierListClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("Solus Tier List");
    private static KeyBinding openPanelKey;

    @Override
    public void onInitializeClient() {
        RoleManager.load();

        // Keybind (default: K, change in Controls)
        openPanelKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.solustierlist.open_panel", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K, "key.categories.solustierlist"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openPanelKey.wasPressed()) openPanel(client);
        });

        // /role reload   and   /role panel   (client-side commands)
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("role")
                        .then(ClientCommandManager.literal("reload").executes(ctx -> {
                            RoleManager.load();
                            ctx.getSource().sendFeedback(Text.literal(
                                    "[Solus Tier List] Reloaded " + RoleManager.all().size() + " roles."));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("panel").executes(ctx -> {
                            MinecraftClient mc = MinecraftClient.getInstance();
                            mc.execute(() -> openPanel(mc));
                            return 1;
                        }))));
    }

    /** Opens the panel only if the local player has "open_panel". */
    public static void openPanel(MinecraftClient client) {
        if (!RoleManager.canOpenPanel()) {
            if (client.player != null) {
                client.player.sendMessage(Text.literal(
                        "[Solus Tier List] You need the open_panel permission.").styled(s -> s.withColor(0xFF5555)), false);
            }
            return;
        }
        client.setScreen(new AdminPanelScreen());
    }
}
