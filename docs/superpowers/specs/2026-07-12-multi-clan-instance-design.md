# Multi-clan / multi-instance support for TitansBattle

**Date:** 2026-07-12  
**Status:** Approved for planning  
**Approach:** TitansBattle owns multi-DB clan discovery + selection (Approach 1)

## Problem

Players can belong to different clans across SimpleClans instance groups (e.g. Survival DB vs OneBlock DB). TitansBattle currently assumes a single local SimpleClans membership and awards league points via the obsolete console command `clanleague addevent <clanName> ...`.

The event server is a dedicated core server: SimpleClans is not the membership source of truth there. TitansBattle must connect read-only to each instance MySQL, let the player pick which clan competes, score that clan through the new ClanLeague API, provide `@` clan chat based on the selection, and expose placeholders for the selected clan.

## Goals

1. Configure one MySQL connection per SimpleClans **instance group** in TitansBattle.
2. Persist a per-player selected clan (`groupId` + `clanId` + display snapshots).
3. Chest GUI (`/tb clan`) to list and select clans across instances.
4. Block `groupMode` event join when no valid clan is selected.
5. Replace `clanleague addevent` console dispatch with `LeaguePointsService`.
6. Server-wide `@` clan chat using the selected clan.
7. Placeholders for selected clan name, tag, and colored tag.

## Non-goals

- Syncing or migrating clans between instance groups.
- Installing SimpleClans on the event server as membership authority.
- Changing ClanLeague storage schema.
- Requiring selected clan for non-`groupMode` games.
- Cross-server clan chat (only players online on the event server).

## Decisions (from brainstorming)

| Topic | Decision |
|-------|----------|
| Event server model | Core server; read-only MySQL to each instance group DB |
| Selection UI | Chest GUI |
| `@` chat recipients | All online players with the same selected `groupId` + `clanId` |
| Changing selection | Anytime (membership still required); 72h clan-lock still applies on join |
| When selection is required | Only `groupMode: true` games |
| Invalid membership | Auto-clear selection on next check (menu, join, placeholders) |
| Architecture | Approach 1 — TB owns multi-DB + selection |

## Architecture

```
TitansBattle (event / core)
├── ClanInstanceRegistry     → read-only JDBC pools per groupId
├── SelectedClanStore        → TB DB table tb_selected_clan
├── ClanSelectMenu           → chest GUI
├── SelectedClanChatListener → @ prefix routing
├── LeaguePointsBridge       → ClanLeague LeaguePointsService
└── GroupManager adapter     → groups = selected clans (not local SC)
```

Instance groups mirror SimpleClans `sync.yml` `instance.group-id` and ClanLeague `groups` registry. Example mapping:

| groupId | Servers sharing that SimpleClans MySQL |
|---------|----------------------------------------|
| `survival` | survival, survival-coragem, survival-fertilidade, survival-exploracao |
| `oneblock` | oneblock |

Config (conceptual):

```yaml
clan-instances:
  survival:
    display-name: "Survival"
    table-prefix: "sc_"
    mysql:
      host: localhost
      port: 3306
      database: simpleclans_survival
      username: ...
      password: ...
  oneblock:
    display-name: "OneBlock"
    table-prefix: "sc_"
    mysql:
      host: localhost
      port: 3306
      database: simpleclans_oneblock
      username: ...
      password: ...
```

One config entry per **instance group**, not per Bungee server.

Soft-depends: `ClanLeague` (required for scoring). Local `SimpleClans` is optional and is **not** used as the membership source on the event server.

## Components

### 1. ClanInstanceRegistry

- Loads `clan-instances` from config; opens read-only pooled connections.
- Lists a player's clans by querying each instance:

```sql
SELECT c.id, c.tag, c.color_tag, c.name
FROM `{prefix}players` p
INNER JOIN `{prefix}clans` c ON p.tag = c.tag
WHERE p.uuid = ?
  AND p.tag IS NOT NULL
  AND p.tag <> ''
```

- Returns immutable `RemoteClanRef(groupId, clanId, tag, colorTag, name, instanceDisplayName)`.
- Membership check: same query filtered to one `groupId` + `clanId`.
- Failures of one instance DB must not block listing from others (log + skip).

### 2. SelectedClanStore

Table `tb_selected_clan`:

| Column | Type | Notes |
|--------|------|-------|
| `uuid` | CHAR(36) PK | Player UUID |
| `group_id` | VARCHAR(64) | Instance group id |
| `clan_id` | BIGINT | `sc_clans.id` |
| `clan_tag` | VARCHAR(25) | Snapshot |
| `clan_name` | VARCHAR(100) | Snapshot |
| `color_tag` | VARCHAR(255) | Snapshot |
| `updated_at` | BIGINT | Epoch millis |

API:

- `get(UUID)`, `set(UUID, RemoteClanRef)`, `clear(UUID)`
- `getValidated(UUID)` — loads stored row, verifies membership via registry; clears and returns empty if invalid

Cache in memory after load; refresh on set/clear and on validation miss.

### 3. ClanSelectMenu + command

- Command: `/tb clan` (alias `/tb selectclan`) opens chest GUI.
- Async: fetch clans from all instances → open inventory on main thread.
- Each slot: item named with instance display-name + clan tag/name; lore shows groupId and whether currently selected.
- Click: save selection, confirm message, close inventory.
- Empty result: message that player has no clans in configured instances.
- Listener cancels inventory click/drag to prevent item theft.

### 4. Join gate & group identity

- For `groupMode` games only: join requires `getValidated(player)`; otherwise cancel with language key pointing to `/tb clan`.
- Replace “must be in a SimpleClans clan” with “must have a valid selected clan”.
- `sameGroup(a, b)`: both have selected clans with equal `groupId` and `clanId`.
- Event join snapshot continues to freeze the group for the match duration (existing `BaseGame.groups` map), keyed by selected clan identity.
- Clan-lock (`ClanLockManager`) continues to use clan identity; identity key becomes `groupId:clanId` (or equivalent) so the same tag in two instances does not collide.
- Selection may change anytime outside of “must still be a member”; lock only blocks **joining** under a different clan within 72h after competing.

### 5. LeaguePointsBridge

Replace all `Bukkit.dispatchCommand(..., "clanleague addevent ...")` call sites with:

```text
LeagueClanRef(groupId, clanId, tag, name)
LeaguePointsRequest(ref, delta, LeagueScope.BOTH, reason, "titansbattle", operationKey)
LeaguePointsService.submit(request)
```

Point amounts unchanged:

- `leaguepoints.first` / `second` / `third`
- `leaguepoints.kill` (+ early kill bonus where applicable)
- kill-the-killer minigame points

`operationKey` examples (deterministic, idempotent):

- Place: `tb:{gameName}:{yyyy-MM-dd}:place:{1|2|3}:{groupId}:{clanId}`
- Kill batch / per-award: `tb:{gameName}:{yyyy-MM-dd}:kill:{groupId}:{clanId}:{killerUuid}:{victimUuid}` (or existing unique kill id if present)
- Minigame: `tb:{gameName}:{yyyy-MM-dd}:ktk:{groupId}:{clanId}:{killerUuid}:{victimUuid}`

If ClanLeague service is unavailable: log a warning and skip (no console-command fallback).

Event server ClanLeague role must be `core` so any registered `groupId` can receive points.

### 6. SelectedClanChatListener

- Listen to async player chat (priority configurable, default HIGH).
- Strip leading Mojang color codes (`§x` / `&x` pairs) like SimpleClans.
- If message content starts with `@` and remainder is non-blank:
  - Require valid selected clan; otherwise send deny message and cancel.
  - Cancel public chat; send formatted message to all online players with the same selected `groupId` + `clanId` (including sender).
- Format from language file (e.g. tag + player name + message).
- Does not depend on SimpleClans chat.

### 7. Placeholders

New:

| Placeholder | Value |
|-------------|-------|
| `%titansbattle_selected_clan_name%` | Selected clan name, or empty |
| `%titansbattle_selected_clan_tag%` | Plain tag, or empty |
| `%titansbattle_selected_clan_color_tag%` | Colored tag, or empty |
| `%titansbattle_selected_clan_group%` | Instance display-name (fallback: `groupId`), or empty |

Existing `%titansbattle_player_group_name%` (and related live group placeholders used for scoreboards) resolve from the **selected** clan when present so UI stays consistent with competition identity.

## Data flow

### Select clan

1. Player runs `/tb clan`.
2. Registry queries each instance DB async.
3. GUI opens; player clicks a clan.
4. Store persists `groupId` + `clanId` + snapshots.
5. Confirm message.

### Join groupMode event

1. Eligibility checks (existing registration rules, etc.).
2. `getValidated(uuid)` — clear if left clan / disbanded.
3. If empty → cancel + instruct `/tb clan`.
4. Clan-lock check against selected identity.
5. Snapshot selected clan into `BaseGame.groups`.

### Award league points

1. Resolve event-snapshot group → `LeagueClanRef`.
2. Build request with points, `BOTH`, reason, deterministic `operationKey`.
3. Submit via Bukkit service; treat `APPLIED` and `ALREADY_APPLIED` as success.

### Clan chat

1. Player sends `@hello`.
2. Listener validates selected clan.
3. Broadcast formatted message to matching online selections.

## Error handling

| Case | Behavior |
|------|----------|
| One instance DB down | Skip that instance in menu; log error |
| All instance DBs down | Empty menu + error message |
| ClanLeague missing | Skip scoring; warn in console |
| Invalid stored selection | Clear; treat as none |
| `@` with no selection | Cancel message; tell player to select a clan |
| Player leaves clan mid-event | Event snapshot keeps competition group for scoring/FF; chat and placeholders use `getValidated` and will clear if membership is gone |

## Testing

- Unit: SQL row → `RemoteClanRef` mapping; validation clears invalid selection.
- Unit: join gate rejects missing selection only when `groupMode`.
- Unit: `@` shortcut parsing (with/without leading color codes).
- Unit: `operationKey` / `LeagueClanRef` construction; mock `LeaguePointsService`.
- Unit: `sameGroup` requires matching `groupId` and `clanId`.
- Integration-style (mocked JDBC): multi-instance listing merges results and tolerates one failing pool.

## Migration / rollout

1. Deploy ClanLeague (`core`) on event server with `groups` containing `survival` and `oneblock`.
2. Configure `clan-instances` MySQL credentials (read-only user preferred).
3. Deploy TitansBattle with new tables/listeners.
4. Remove reliance on console `clanleague addevent` (command no longer required for TB).
5. Players must open `/tb clan` before joining clan events.

## Open implementation notes (resolved choices)

- Clan-lock identity: use `groupId + ":" + clanId` as the stored lock key (not tag alone).
- Command permission: reuse existing TitansBattle player permission for join-related commands; no admin-only gate on `/tb clan`.
- GUI size: single chest (27 or 54) is enough for typical “few clans per player”; no pagination in v1.
