package com.dishanhai.ftb_quest_nexus.mixin;

import com.dishanhai.ftb_quest_nexus.client.QuestHighlight;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestButton;
import dev.ftb.mods.ftbquests.quest.Quest;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;

/** Author: dishanhai. Tint the normal quest shape while retaining its icon and status overlays. */
@Mixin(value = QuestButton.class, remap = false)
public abstract class FtbQuestButtonHighlightMixin {
    @Shadow @Final Quest quest;

    @ModifyArg(method = "draw", index = 0,
            slice = @Slice(from = @At(value = "INVOKE",
                    target = "Ldev/ftb/mods/ftbquests/quest/QuestShape;getShape()Ldev/ftb/mods/ftblibrary/icon/ImageIcon;",
                    ordinal = 0)),
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Ldev/ftb/mods/ftblibrary/icon/ImageIcon;withColor(Ldev/ftb/mods/ftblibrary/icon/Color4I;)Ldev/ftb/mods/ftblibrary/icon/ImageIcon;"))
    private Color4I nexus$highlightFill(Color4I original) {
        if (QuestHighlight.prerequisite(quest) == QuestHighlight.Prerequisite.ACTIONABLE) {
            return QuestHighlight.BLOCKER_FILL;
        }
        return QuestHighlight.appliesTo(quest) ? QuestHighlight.FILL : original;
    }

    @ModifyArg(method = "draw", index = 0,
            slice = @Slice(from = @At(value = "INVOKE",
                    target = "Ldev/ftb/mods/ftbquests/quest/QuestShape;getOutline()Ldev/ftb/mods/ftblibrary/icon/ImageIcon;",
                    ordinal = 0)),
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Ldev/ftb/mods/ftblibrary/icon/ImageIcon;withColor(Ldev/ftb/mods/ftblibrary/icon/Color4I;)Ldev/ftb/mods/ftblibrary/icon/ImageIcon;"))
    private Color4I nexus$highlightOutline(Color4I original) {
        return switch (QuestHighlight.prerequisite(quest)) {
            case ACTIONABLE -> QuestHighlight.BLOCKER_OUTLINE;
            case LOCKED -> QuestHighlight.PREREQUISITE_OUTLINE;
            case NONE -> QuestHighlight.appliesTo(quest) ? QuestHighlight.OUTLINE : original;
        };
    }
}
