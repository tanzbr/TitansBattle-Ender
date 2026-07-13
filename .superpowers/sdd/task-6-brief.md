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

### Task 6: Join gate + language for missing selection

**Files:**
- Modify: `src/main/java/me/roinujnosde/titansbattle/listeners/JoinGameListener.java` (message key only if needed)
- Modify: `src/main/resources/language-en.yml`, `language-pt_BR.yml` (and optionally pl/ru)
- Modify: `src/main/java/me/roinujnosde/titansbattle/BaseGame.java` — clan-lock already uses `getId()`; ensure join uses selected group
- Test: `src/test/java/me/roinujnosde/titansbattle/clans/SelectedClanJoinGateTest.java`

**Behavior:**
- `JoinGameListener.groupMode` already cancels when `warrior.getGroup() == null` with `not_in_a_group`.
- Update language strings to mention `/tb clan`.
- Before `onJoin` / in `canJoin`, call `store.getValidated(uuid)` so invalid membership clears and `getGroup()` returns null.
- Hook validation in `SelectedClanGroupManager.getGroup` **or** explicitly in `BaseGame.canJoin` / `TBCommands.join` — prefer validating inside `getGroup` only when a flag is set is messy; **prefer** `BaseGame.canJoin` for groupMode:

```java
if (getConfig().isGroupMode()) {
    plugin.getSelectedClanStore().ifPresent(store -> store.getValidated(warrior.getUniqueId()));
}
```

Then existing `JoinGameListener` + clan-lock paths work.

- [ ] **Step 1: Failing unit test for validation-before-join helper**

```java
@Test
void validatedMissingSelectionMeansNoGroup() {
    // store empty → manager.getGroup returns null
}
@Test
void validatedInvalidClearsAndReturnsNull() { ... }
```

- [ ] **Step 2–4: Implement validation call site + update messages**

`not_in_a_group` (en): `"&b» You must select a clan with /tb clan before joining!"`  
(pt): `"&b» Você precisa selecionar um clan com /tb clan antes de entrar!"`

Add keys for menu/chat later in Task 7/9, or add all language keys in Task 7.

- [ ] **Step 5: Commit** (if requested)

```bash
git commit -m "feat: require validated selected clan to join groupMode events"
```

---
