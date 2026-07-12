package me.roinujnosde.titansbattle.clans;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SelectedClanChatShortcutTest {

    @Test
    void stripsAtPrefix() {
        assertEquals("hello", SelectedClanChatShortcut.getClanChatShortcutMessage("@hello"));
    }

    @Test
    void skipsLeadingColorCodes() {
        assertEquals("§chello", SelectedClanChatShortcut.getClanChatShortcutMessage("§c@hello"));
    }

    @Test
    void returnsNullWhenNoAt() {
        assertNull(SelectedClanChatShortcut.getClanChatShortcutMessage("hello"));
    }

    @Test
    void returnsNullWhenEmptyAfterAt() {
        assertNull(SelectedClanChatShortcut.getClanChatShortcutMessage("@   "));
    }
}
