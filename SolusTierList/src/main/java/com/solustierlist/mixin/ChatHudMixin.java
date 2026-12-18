package com.solustierlist.mixin;

import com.solustierlist.RoleEntry;
import com.solustierlist.RoleManager;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Chat: "<venzilmc> hi" becomes "[Owner] ◆ HT1 venzilmc: hi" (vanilla format only). */
@Mixin(ChatHud.class)
public abstract class ChatHudMixin {
    private static final Pattern VANILLA = Pattern.compile("^<([A-Za-z0-9_]{1,16})> (.*)$", Pattern.DOTALL);

    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
            at = @At("HEAD"), argsOnly = true)
    private Text solustierlist$prefix(Text original) {
        Matcher m = VANILLA.matcher(original.getString());
        if (!m.matches()) return original;
        RoleEntry e = RoleManager.get(m.group(1));
        if (e == null) return original;
        Text tag = RoleManager.tierTag(e);
        if (tag == null && !e.hasRole()) return original;

        MutableText out = Text.empty();
        if (e.hasRole()) out.append(RoleManager.coloredRole(e, "[%s] "));
        if (tag != null) out.append(tag).append(" ");
        return out.append(Text.literal(m.group(1) + ": " + m.group(2)));
    }
}
