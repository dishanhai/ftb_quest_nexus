package com.dishanhai.ftb_quest_nexus.client;

import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.TabButton;
import net.minecraft.network.chat.Component;

/** Author: dishanhai. The task book's highlight toggle. */
public final class QuestHighlightButton extends TabButton {
    private boolean shortcutDown;

    public QuestHighlightButton(Panel parent) {
        super(parent, Component.empty(), Icon.getIcon(QuestHighlight.INCOMPLETE_ICON));
        updateIcon(ClientQuestFile.getInstance());
    }

    @Override
    public Component getTitle() {
        return QuestHighlight.buttonTitle(ClientQuestFile.getInstance());
    }

    @Override
    public void addMouseOverText(TooltipList list) {
        list.add(getTitle());
    }

    @Override
    public void onClicked(MouseButton button) {
        if (button.isLeft()) {
            playClickSound();
            toggleHighlight();
        }
    }

    @Override
    public boolean keyPressed(Key key) {
        var modifiers = key.modifiers();
        if (!key.is(QuestHighlight.TOGGLE_KEY) || questScreen.isViewingQuest()
                || modifiers.shift() || modifiers.control() || modifiers.alt() || modifiers.start()) {
            return false;
        }
        if (!shortcutDown) {
            shortcutDown = true;
            toggleHighlight();
        }
        return true;
    }

    @Override
    public boolean keyReleased(Key key) {
        if (key.is(QuestHighlight.TOGGLE_KEY)) shortcutDown = false;
        return false;
    }

    @Override
    public void onClosed() {
        shortcutDown = false;
        super.onClosed();
    }

    private void toggleHighlight() {
        ClientQuestFile file = ClientQuestFile.getInstance();
        QuestHighlight.toggle(file);
        updateIcon(file);
    }

    private void updateIcon(ClientQuestFile file) {
        setIcon(Icon.getIcon(QuestHighlight.INCOMPLETE_ICON).withColor(
                QuestHighlight.isEnabled(file) ? QuestHighlight.OUTLINE : QuestHighlight.INACTIVE_ICON));
    }
}
