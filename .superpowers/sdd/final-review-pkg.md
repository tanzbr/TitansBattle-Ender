# Final Branch Review Package
Merge-base: f485fa3a8831ab7d72bc06742dbd2d5591b8e688
Head: 8618fde2c547527d4f8f88b9d2a1baa55ecee836

## Commits
8618fde fix: restore TBExpansionPlaceholderTest compile imports
19397a3 feat: wire multi-clan selection, league bridge, and chat on enable
0d24ee4 feat: add placeholders for selected multi-instance clan
f54dfc9 feat: add @ selected-clan chat on the event server
01ecac5 feat: award ClanLeague points via LeaguePointsService API
d1a75bb feat: add /tb clan chest menu for multi-instance clan selection
a179c11 feat: require validated selected clan to join groupMode events
04584c1 feat: use selected clan as TitansBattle group identity
872ebb5 fix: do not clear selected clan when registry is not wired
96fbac5 feat: persist and validate selected clan in TitansBattle DB
f99fda3 feat: query player clans across SimpleClans instance databases
60763ac feat: load clan-instances MySQL config for multi-group clans
d0ab0f4 feat: add RemoteClanRef domain model for multi-instance clans
f1ed136 docs: add multi-clan multi-instance design and implementation plan

## Stat
 .superpowers/sdd/task-6-report.md                  |  48 ++
 .superpowers/sdd/task-8-report.md                  |  67 ++
 .../plans/2026-07-12-multi-clan-instance.md        | 884 +++++++++++++++++++++
 .../specs/2026-07-12-multi-clan-instance-design.md | 260 ++++++
 pom.xml                                            |   6 +
 .../java/me/roinujnosde/titansbattle/BaseGame.java |  16 +-
 .../me/roinujnosde/titansbattle/TitansBattle.java  |  47 +-
 .../titansbattle/clans/ClanInstanceDefinition.java |  37 +
 .../titansbattle/clans/ClanInstanceQuery.java      |  70 ++
 .../titansbattle/clans/ClanInstanceRegistry.java   |  71 ++
 .../titansbattle/clans/ClanSelectMenu.java         | 149 ++++
 .../titansbattle/clans/RemoteClanRef.java          |  48 ++
 .../clans/SelectedClanChatShortcut.java            |  33 +
 .../titansbattle/clans/SelectedClanRepository.java |  20 +
 .../titansbattle/clans/SelectedClanStore.java      |  68 ++
 .../titansbattle/commands/TBCommands.java          |  12 +
 .../games/EliminationTournamentGame.java           |  17 +-
 .../titansbattle/games/FreeForAllGame.java         |  49 +-
 .../titansbattle/hooks/papi/TBExpansion.java       |  29 +-
 .../titansbattle/league/LeaguePointsBridge.java    | 105 +++
 .../listeners/ClanSelectMenuListener.java          |  42 +
 .../listeners/SelectedClanChatListener.java        |  49 ++
 .../titansbattle/managers/ConfigManager.java       |  27 +
 .../titansbattle/managers/DatabaseManager.java     |   9 +
 .../managers/JdbcSelectedClanRepository.java       | 145 ++++
 .../titansbattle/managers/ListenerManager.java     |  16 +
 .../managers/SelectedClanGroupManager.java         |  53 ++
 .../titansbattle/types/SelectedClanGroup.java      |  54 ++
 src/main/resources/config.yml                      |  21 +
 src/main/resources/language-en.yml                 |  10 +-
 src/main/resources/language-pt_BR.yml              |  10 +-
 src/main/resources/plugin.yml                      |   5 +
 .../clans/ClanInstanceRegistryTest.java            |  49 ++
 .../titansbattle/clans/ClanSelectMenuTest.java     |  30 +
 .../titansbattle/clans/RemoteClanRefTest.java      |  27 +
 .../clans/SelectedClanChatShortcutTest.java        |  29 +
 .../clans/SelectedClanJoinGateTest.java            | 113 +++
 .../titansbattle/clans/SelectedClanStoreTest.java  | 111 +++
 .../hooks/papi/TBExpansionPlaceholderTest.java     | 125 +++
 .../league/LeaguePointsBridgeTest.java             |  73 ++
 .../managers/ConfigManagerClanInstancesTest.java   |  45 ++
 .../managers/SelectedClanGroupManagerTest.java     | 114 +++
 42 files changed, 3168 insertions(+), 25 deletions(-)


