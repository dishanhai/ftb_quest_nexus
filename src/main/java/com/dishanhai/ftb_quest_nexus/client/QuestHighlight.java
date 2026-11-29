package com.dishanhai.ftb_quest_nexus.client;

import com.dishanhai.ftb_quest_nexus.mixin.FtbQuestDependencyAccessor;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.ChapterGroup;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestObject;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.task.Task;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Author: dishanhai. Client-only task book display state. */
public final class QuestHighlight {
    public static final int TOGGLE_KEY = GLFW.GLFW_KEY_H;
    public static final Color4I FILL = Color4I.rgb(0xFFF1CA);
    public static final Color4I OUTLINE = Color4I.rgb(0xFFD45A);
    public static final Color4I BLOCKER_FILL = Color4I.rgb(0xC1F7FF);
    public static final Color4I BLOCKER_OUTLINE = Color4I.rgb(0x48DFFC);
    public static final Color4I PREREQUISITE_OUTLINE = Color4I.rgb(0x74AEBE);
    public static final Color4I INACTIVE_ICON = Color4I.rgb(0xBAC3D2);
    public static final String INCOMPLETE_ICON = "ftb_quest_nexus:textures/gui/quest_highlight_incomplete.png";
    public static final String PREREQUISITE_ICON = "ftb_quest_nexus:textures/gui/quest_highlight_prerequisite.png";

    private static WeakReference<ClientQuestFile> enabledFile = new WeakReference<>(null);
    private static WeakReference<Quest> prerequisiteTarget = new WeakReference<>(null);
    private static Map<Long, Prerequisite> prerequisites = Map.of();
    private static long evaluatedAt;

    public enum Prerequisite { NONE, LOCKED, ACTIONABLE }

    private QuestHighlight() {}

    public static boolean isEnabled(ClientQuestFile file) {
        return file != null && enabledFile.get() == file;
    }

    public static void toggle(ClientQuestFile file) {
        enabledFile = new WeakReference<>(isEnabled(file) ? null : file);
    }

    public static Component buttonTitle(ClientQuestFile file) {
        return Component.translatable(isEnabled(file)
                ? "gui.ftb_quest_nexus.quests.highlight.disable"
                : "gui.ftb_quest_nexus.quests.highlight.enable");
    }

    public static boolean appliesTo(Quest quest) {
        if (!(quest.getQuestFile() instanceof ClientQuestFile file) || !isEnabled(file)) return false;
        TeamData team = file.selfTeamData;
        return team != null && !team.isCompleted(quest) && team.canStartTasks(quest) && quest.isVisible(team);
    }

    public static boolean isPrerequisiteTarget(Quest quest) {
        return prerequisiteTarget.get() == quest;
    }

    public static void togglePrerequisites(Quest quest) {
        prerequisiteTarget = new WeakReference<>(isPrerequisiteTarget(quest) ? null : quest);
        prerequisites = Map.of();
        Quest target = prerequisiteTarget.get();
        if (target != null && target.getQuestFile() instanceof ClientQuestFile file) {
            refreshPrerequisites(target, file.selfTeamData, System.nanoTime());
        }
    }

    public static Component prerequisiteTitle(Quest quest) {
        if (isPrerequisiteTarget(quest)) {
            return Component.translatable("gui.ftb_quest_nexus.quests.prerequisite.disable");
        }
        if (quest.getQuestFile() instanceof ClientQuestFile file
                && file.selfTeamData != null && isBlockedByPrerequisites(quest, file.selfTeamData)) {
            return Component.translatable("gui.ftb_quest_nexus.quests.prerequisite.enable");
        }
        return Component.translatable("gui.ftb_quest_nexus.quests.prerequisite.clear");
    }

    public static Prerequisite prerequisite(Quest quest) {
        Quest target = prerequisiteTarget.get();
        if (target == null || quest.getQuestFile() != target.getQuestFile()
                || !(quest.getQuestFile() instanceof ClientQuestFile file)) return Prerequisite.NONE;

        // Only scan the selected dependency graph, and allow time for team updates and cooldowns.
        long now = System.nanoTime();
        if (now - evaluatedAt >= 250_000_000L) {
            if (file.getQuest(target.id) != target) {
                prerequisiteTarget.clear();
                prerequisites = Map.of();
                return Prerequisite.NONE;
            }
            refreshPrerequisites(target, file.selfTeamData, now);
        }
        return prerequisites.getOrDefault(quest.id, Prerequisite.NONE);
    }

    private static boolean isBlockedByPrerequisites(Quest quest, TeamData team) {
        return quest.isVisible(team) && !team.isCompleted(quest)
                && !team.areDependenciesComplete(quest) && !team.canStartTasks(quest)
                && !team.isExcludedByOtherQuestline(quest);
    }

    private static void refreshPrerequisites(Quest target, TeamData team, long now) {
        evaluatedAt = now;
        if (team == null || !isBlockedByPrerequisites(target, team)) {
            prerequisites = Map.of();
            return;
        }

        Map<Long, Prerequisite> result = new HashMap<>();
        Set<Long> visited = new HashSet<>();
        ArrayDeque<QuestObject> pending = new ArrayDeque<>();
        visited.add(target.id);
        addUnmetDependencies(target, team, pending);
        while (!pending.isEmpty()) {
            QuestObject object = pending.removeFirst();
            if (!visited.add(object.id) || team.isExcludedByOtherQuestline(object)) continue;
            if (object instanceof Quest quest) {
                boolean actionable = team.canStartTasks(quest);
                if (quest.isVisible(team)) {
                    result.put(quest.id, actionable ? Prerequisite.ACTIONABLE : Prerequisite.LOCKED);
                }
                if (!actionable) addUnmetDependencies(quest, team, pending);
            } else if (object instanceof Task task) {
                pending.add(task.getQuest());
            } else if (object instanceof Chapter chapter) {
                for (Quest quest : chapter.getQuests()) {
                    if (!team.isCompleted(quest) && !quest.isOptionalForProgression(team)) pending.add(quest);
                }
            } else if (object instanceof ChapterGroup group) {
                for (Chapter chapter : group.getChapters()) {
                    if (!team.isCompleted(chapter)) pending.add(chapter);
                }
            }
        }
        prerequisites = result;
    }

    private static void addUnmetDependencies(Quest quest, TeamData team, ArrayDeque<QuestObject> pending) {
        if (team.areDependenciesComplete(quest)) return;
        boolean requireCompletion = ((FtbQuestDependencyAccessor) (Object) quest)
                .nexus$getDependencyRequirement().needCompletion();
        quest.streamDependencies()
                .filter(dependency -> requireCompletion ? !team.isCompleted(dependency) : !team.isStarted(dependency))
                .forEach(pending::addLast);
    }
}
