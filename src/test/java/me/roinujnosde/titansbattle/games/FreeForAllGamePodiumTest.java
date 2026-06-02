package me.roinujnosde.titansbattle.games;

import me.roinujnosde.titansbattle.BaseGame;
import me.roinujnosde.titansbattle.BaseGameConfiguration;
import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.managers.GameManager;
import me.roinujnosde.titansbattle.types.GameConfiguration;
import me.roinujnosde.titansbattle.types.Group;
import me.roinujnosde.titansbattle.types.GroupData;
import me.roinujnosde.titansbattle.types.Warrior;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FreeForAllGamePodiumTest {

    @Test
    void eliminatedGroupMembersAreNotDuplicatedInPodium() throws Exception {
        TestableFreeForAllGame game = newGame();
        TestGroup group = new TestGroup("A", "Clan A");
        List<Warrior> clanMembers = createWarriors(7);
        for (Warrior warrior : clanMembers) {
            addParticipantSnapshot(game, warrior, group);
        }
        group.addMembers(clanMembers);

        setParticipants(game, new ArrayList<>());
        setCasualties(game, new HashSet<>(clanMembers));

        Warrior lastEliminated = clanMembers.get(clanMembers.size() - 1);
        trackEliminationIfNecessary(game, lastEliminated);
        determinePodiumFromEliminations(game);

        assertEquals(group, getField(game, "secondPlaceGroup"));
        assertEquals(7, getWarriorListField(game, "secondPlaceWinners").size());
    }

    @Test
    void repeatedGroupEliminationDoesNotOccupySecondAndThirdPlace() throws Exception {
        TestableFreeForAllGame game = newGame();
        TestGroup group = new TestGroup("A", "Clan A");
        Warrior firstEliminated = createWarrior();
        Warrior readdedEliminated = createWarrior();
        group.addMembers(List.of(firstEliminated, readdedEliminated));
        addParticipantSnapshot(game, firstEliminated, group);
        addParticipantSnapshot(game, readdedEliminated, group);

        setParticipants(game, new ArrayList<>());
        setCasualties(game, new HashSet<>(List.of(firstEliminated)));
        trackEliminationIfNecessary(game, firstEliminated);

        setCasualties(game, new HashSet<>(List.of(firstEliminated, readdedEliminated)));
        trackEliminationIfNecessary(game, readdedEliminated);
        determinePodiumFromEliminations(game);

        assertEquals(group, getField(game, "secondPlaceGroup"));
        assertNotEquals(getField(game, "secondPlaceGroup"), getField(game, "thirdPlaceGroup"));
    }

    private TestableFreeForAllGame newGame() throws Exception {
        TitansBattle plugin = mock(TitansBattle.class);
        when(plugin.getGameManager()).thenReturn(mock(GameManager.class));

        GameConfiguration config = new GameConfiguration();
        TestableFreeForAllGame game = new TestableFreeForAllGame(plugin, config);
        setField(config, BaseGameConfiguration.class, "groupMode", true);
        return game;
    }

    private List<Warrior> createWarriors(int count) {
        List<Warrior> warriors = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            warriors.add(createWarrior());
        }
        return warriors;
    }

    private Warrior createWarrior() {
        Warrior warrior = mock(Warrior.class);
        when(warrior.getUniqueId()).thenReturn(UUID.randomUUID());
        return warrior;
    }

    @SuppressWarnings("unchecked")
    private void addParticipantSnapshot(FreeForAllGame game, Warrior warrior, Group group) throws Exception {
        ((Map<Warrior, Group>) getField(game, BaseGame.class, "groups")).put(warrior, group);
    }

    @SuppressWarnings("unchecked")
    private void setParticipants(FreeForAllGame game, List<Warrior> participants) throws Exception {
        List<Warrior> field = (List<Warrior>) getField(game, BaseGame.class, "participants");
        field.clear();
        field.addAll(participants);
    }

    @SuppressWarnings("unchecked")
    private void setCasualties(FreeForAllGame game, Set<Warrior> casualties) throws Exception {
        Set<Warrior> field = (Set<Warrior>) getField(game, BaseGame.class, "casualties");
        field.clear();
        field.addAll(casualties);
    }

    private void trackEliminationIfNecessary(FreeForAllGame game, Warrior warrior) throws Exception {
        Method method = FreeForAllGame.class.getDeclaredMethod("trackEliminationIfNecessary", Warrior.class);
        method.setAccessible(true);
        method.invoke(game, warrior);
    }

    private void determinePodiumFromEliminations(FreeForAllGame game) throws Exception {
        Method method = FreeForAllGame.class.getDeclaredMethod("determinePodiumFromEliminations");
        method.setAccessible(true);
        method.invoke(game);
    }

    @SuppressWarnings("unchecked")
    private List<Warrior> getWarriorListField(FreeForAllGame game, String name) throws Exception {
        return (List<Warrior>) getField(game, name);
    }

    private Object getField(FreeForAllGame game, String name) throws Exception {
        return getField(game, FreeForAllGame.class, name);
    }

    private Object getField(Object target, Class<?> declaringClass, String name) throws Exception {
        Field field = declaringClass.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private void setField(Object target, Class<?> declaringClass, String name, Object value) throws Exception {
        Field field = declaringClass.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static class TestableFreeForAllGame extends FreeForAllGame {

        private TestableFreeForAllGame(TitansBattle plugin, GameConfiguration config) {
            super(plugin, config);
        }
    }

    private static class TestGroup extends Group {

        private final String id;
        private final String name;
        private final Set<UUID> members = new HashSet<>();

        private TestGroup(String id, String name) {
            super(new GroupData());
            this.id = id;
            this.name = name;
        }

        private void addMembers(List<Warrior> warriors) {
            warriors.stream().map(Warrior::getUniqueId).forEach(members::add);
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public void disband() {
        }

        @Override
        public boolean isMember(UUID uuid) {
            return members.contains(uuid);
        }

        @Override
        public boolean isLeaderOrOfficer(UUID uuid) {
            return false;
        }
    }
}
