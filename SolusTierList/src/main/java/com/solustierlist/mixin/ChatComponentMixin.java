package com.solustierlist.mixin;

import com.solustierlist.RoleEntry;
import com.solustierlist.RoleManager;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Chat: "<venzilmc> hi" becomes "[Owner] ◆ HT1 venzilmc: hi" (vanilla format only).
 * Applies to every addMessage overload; the result no longer matches "<name>",
 * so a message that passes through two overloads is only rewritten once.
 */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
    private static final Pattern VANILLA = Pattern.compile("^<([A-Za-z0-9_]{1,16})> (.*)$", Pattern.DOTALL);

    @ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true)
    private Component solustierlist$prefix(Component original) {
        Matcher m = VANILLA.matcher(original.getString());
        if (!m.matches()) return original;
        RoleEntry e = RoleManager.get(m.group(1));
        if (e == null) return original;
        Component tag = RoleManager.tierTag(e);
        if (tag == null && !e.hasRole()) return original;

        MutableComponent out = Component.empty();
        if (e.hasRole()) out.append(RoleManager.coloredRole(e, "[%s] "));
        if (tag != null) out.append(tag).append(" ");
        return out.append(Component.literal(m.group(1) + ": " + m.group(2)));
    }
}
