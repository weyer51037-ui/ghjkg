package com.solustierlist.mixin;

import com.solustierlist.RoleEntry;
import com.solustierlist.RoleManager;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tab list: "venzilmc ◆ HT1 [Owner]". */
@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {

    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void solustierlist$append(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        Text name = cir.getReturnValue();
        if (name == null) return;
        RoleEntry e = RoleManager.findInName(name.getString());
        if (e == null) return;
        Text tag = RoleManager.tierTag(e);
        if (tag == null && !e.hasRole()) return;
        MutableText out = name.copy();
        if (tag != null) out.append(" ").append(tag);
        if (e.hasRole()) out.append(" ").append(RoleManager.coloredRole(e, "[%s]"));
        cir.setReturnValue(out);
    }
}
