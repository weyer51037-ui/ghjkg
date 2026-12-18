package com.solustierlist;

import com.mojang.blaze3d.platform.InputConstants;
import com.solustierlist.gui.AdminPanelScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SolusTierListClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("SolusTierList");
    private static KeyMapping openPanelKey;

    @Override
    public void onInitializeClient() {
        RoleManager.load();

        // Keybind (default K, rebind in Controls). Category name comes from the lang file.
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("solustierlist", "main"));
        openPanelKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.solustierlist.open_panel", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openPanelKey.consumeClick()) openPanel(client);
        });

        // /role reload   and   /role panel   (client-side commands)
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal("role")
                        .then(ClientCommands.literal("reload").executes(ctx -> {
                            RoleManager.load();
                            ctx.getSource().sendFeedback(Component.literal(
                                    "[Solus Tier List] Reloaded " + RoleManager.all().size() + " players."));
                            return 1;
                        }))
                        .then(ClientCommands.literal("panel").executes(ctx -> {
                            Minecraft mc = Minecraft.getInstance();
                            mc.execute(() -> openPanel(mc));
                            return 1;
                        }))));
    }

    /** Opens the panel only if the local player has "open_panel". */
    public static void openPanel(Minecraft client) {
        if (!RoleManager.canOpenPanel()) {
            if (client.player != null) {
                client.player.displayClientMessage(Component.literal(
                        "[Solus Tier List] You need the open_panel permission.")
                        .withStyle(s -> s.withColor(0xFF5555)), false);
            }
            return;
        }
        client.gui.setScreen(new AdminPanelScreen());
    }
}
