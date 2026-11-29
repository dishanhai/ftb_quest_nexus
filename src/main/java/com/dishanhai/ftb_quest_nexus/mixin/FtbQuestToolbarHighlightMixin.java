package com.dishanhai.ftb_quest_nexus.mixin;

import com.dishanhai.ftb_quest_nexus.client.QuestHighlightButton;
import dev.ftb.mods.ftbquests.client.gui.quests.OtherButtonsPanelTop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Author: dishanhai. Append to FTB Quests' existing right toolbar layout. */
@Mixin(value = OtherButtonsPanelTop.class, remap = false)
public abstract class FtbQuestToolbarHighlightMixin {
    @Inject(method = "addWidgets", at = @At("TAIL"))
    private void nexus$addHighlightButton(CallbackInfo ci) {
        OtherButtonsPanelTop panel = (OtherButtonsPanelTop) (Object) this;
        panel.add(new QuestHighlightButton(panel));
    }
}
