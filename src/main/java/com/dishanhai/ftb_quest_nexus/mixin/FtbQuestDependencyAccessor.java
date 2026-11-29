package com.dishanhai.ftb_quest_nexus.mixin;

import dev.ftb.mods.ftbquests.quest.DependencyRequirement;
import dev.ftb.mods.ftbquests.quest.Quest;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Author: dishanhai. Reads whether an FTB prerequisite must be started or completed. */
@Mixin(value = Quest.class, remap = false)
public interface FtbQuestDependencyAccessor {
    @Accessor("dependencyRequirement")
    DependencyRequirement nexus$getDependencyRequirement();
}
