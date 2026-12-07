package me.roinujnosde.titansbattle.clans;

import org.jetbrains.annotations.Nullable;

public final class SelectedClanChatShortcut {

    private SelectedClanChatShortcut() {
    }

    public static @Nullable String getClanChatShortcutMessage(@Nullable String message) {
        if (message == null || message.isEmpty()) {
            return null;
        }
        int index = 0;
        while (index + 1 < message.length()) {
            char marker = message.charAt(index);
            if (marker != '§' && marker != '&') {
                break;
            }
            index += 2;
        }
        String prefix = message.substring(0, index);
        String rest = message.substring(index);
        if (!rest.startsWith("@")) {
            return null;
        }
        String content = rest.substring(1);
        if (content.trim().isEmpty()) {
            return null;
        }
        return prefix + content;
    }
}
