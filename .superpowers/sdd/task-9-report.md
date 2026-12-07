# Task 9 Report: `@` selected-clan chat

## Status: Complete

## What was implemented

### `SelectedClanChatShortcut`
- Pure parser: `getClanChatShortcutMessage(String)` — skips leading `§`/`&` color pairs, requires `@`, strips it, returns null when no `@` or empty trimmed content.

### `SelectedClanChatListener`
- `AsyncPlayerChatEvent`, priority `HIGH`.
- Parses shortcut; no match → return.
- `store.getValidated(sender)` — empty → cancel, deny message.
- Cancel event; format via `selected-clan-chat`; deliver to online players whose `store.get(uuid)` equals sender's `RemoteClanRef` (groupId + clanId).

### Wiring
- `ListenerManager.registerGeneralListeners`: registers when `ClanSelectMenu` present (same gate as menu listener).

### Language (en + pt_BR)
- `selected-clan-chat`: `&7[{0}&7] &f{1}: &7{2}` (colorTag, name, message)
- `selected-clan-chat-deny`: must select clan before clan chat

## Tests

`SelectedClanChatShortcutTest` — 4 tests, all PASS:
- `stripsAtPrefix`
- `skipsLeadingColorCodes`
- `returnsNullWhenNoAt`
- `returnsNullWhenEmptyAfterAt`

```bash
mvn -q test "-Dtest=SelectedClanChatShortcutTest"  # 4/4 PASS
```

## Files changed

| File | Action |
|------|--------|
| `src/main/java/.../clans/SelectedClanChatShortcut.java` | Created |
| `src/main/java/.../listeners/SelectedClanChatListener.java` | Created |
| `src/main/java/.../managers/ListenerManager.java` | Register chat listener |
| `src/main/resources/language-en.yml` | format + deny keys |
| `src/main/resources/language-pt_BR.yml` | format + deny keys |
| `src/test/java/.../clans/SelectedClanChatShortcutTest.java` | Created |

## Concerns / deferred

- **No listener integration test** — `AsyncPlayerChatEvent` delivery/recipient filtering not unit-tested; parser fully covered.
- **Recipients use `get`, not `getValidated`** — per brief; stale selections may still receive until cleared elsewhere.
- **`AsyncPlayerChatEvent` deprecated** on newer Paper; acceptable for current API target.

## Commit

```
feat: add @ selected-clan chat on the event server
```
