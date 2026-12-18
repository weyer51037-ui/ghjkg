package com.solustierlist.mixin;

import com.solustierlist.RoleEntry;
import com.solustierlist.RoleManager;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Chat: turns the vanilla "<venzilmc> hello" into "[Owner] venzilmc: hello".
 * Only vanilla-style "<name> message" lines are rewritten; servers with a
 * custom chat format are left alone.
 */
@Mixin(ChatHud.class)
public abstract class ChatHudMixin {
    private static final Pattern VANILLA = Pattern.compile("^<([A-Za-z0-9_]{1,16})> (.*)$", Pattern.DOTALL);

    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
            at = @At("HEAD"), argsOnly = true)
    private Text solustierlist$prefixRole(Text original) {
        Matcher m = VANILLA.matcher(original.getString());
        if (!m.matches()) return original;
        RoleEntry role = RoleManager.get(m.group(1));
        if (role == null) return original;
        return Text.empty()
                .append(RoleManager.coloredRole(role, "[%s] "))
                .append(Text.literal(m.group(1) + ": " + m.group(2)));
    }
}
