## Global Constraints

- One config entry per SimpleClans **instance group** (`survival`, `oneblock`), not per Bungee server.
- Selected clan required **only** when `groupMode: true`.
- Invalid membership → auto-clear selection on menu/join/placeholder validation.
- Clan-lock identity key = `groupId + ":" + clanId` (never tag alone).
- League scoring uses `LeagueScope.BOTH`, `createdBy = "titansbattle"`, deterministic `operationKey`; no console-command fallback.
- `@` chat is server-wide to online players with the same selected `groupId` + `clanId`.
- Do not install SimpleClans as membership authority on the event server.
- Prefer TDD: failing test → implement → pass → commit per task.
- Do not commit unless the user asked for commits in the session; if commits are requested, use the messages in each task.

---

### Task 9: `@` clan chat

**Files:**
- Create: `src/main/java/me/roinujnosde/titansbattle/clans/SelectedClanChatShortcut.java`
- Create: `src/main/java/me/roinujnosde/titansbattle/listeners/SelectedClanChatListener.java`
- Modify: `ListenerManager.java`
- Modify: language files — format + deny
- Test: `src/test/java/me/roinujnosde/titansbattle/clans/SelectedClanChatShortcutTest.java`

**Interfaces:**
- Produces: `static String getClanChatShortcutMessage(String message)` — same rules as SimpleClans (skip leading `§`/`&` color pairs; require `@`; strip `@`; empty content → null)

- [ ] **Step 1: Failing tests**

```java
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
```

- [ ] **Step 2–4: Implement parser + listener**

Listener (`AsyncPlayerChatEvent`, priority HIGH):

1. Parse shortcut; if null, return.
2. `store.getValidated(player)` — if empty, cancel, send deny, return.
3. Cancel event; format message; for each online player, if their `store.get(uuid)` equals sender’s ref, send message.

Format key example: `selected-clan-chat: "&7[{0}&7] &f{1}: &7{2}"` with colorTag, player name, message.

- [ ] **Step 5: Commit** (if requested)

```bash
git commit -m "feat: add @ selected-clan chat on the event server"
```

---
