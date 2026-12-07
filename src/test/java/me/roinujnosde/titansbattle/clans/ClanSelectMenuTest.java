package me.roinujnosde.titansbattle.clans;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClanSelectMenuTest {

    @Test
    void mapsSlotsToClansInOrder() {
        List<RemoteClanRef> clans = List.of(
                new RemoteClanRef("survival", 1L, "a", "a", "A", "Survival"),
                new RemoteClanRef("oneblock", 2L, "b", "b", "B", "OneBlock"));
        Map<Integer, RemoteClanRef> map = ClanSelectMenu.mapSlots(clans);
        assertEquals("survival", map.get(0).getGroupId());
        assertEquals("oneblock", map.get(1).getGroupId());
    }

    @Test
    void buildDisplayNameFormatsInstanceAndTag() {
        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "&csv", "Survivors", "Survival");
        String displayName = ClanSelectMenu.buildDisplayName(ref);
        assertTrue(displayName.contains("Survival"));
        assertTrue(displayName.contains("sv"));
    }

    @Test
    void buildPlainLabelFormatsInstanceAndTagWithoutColors() {
        RemoteClanRef ref = new RemoteClanRef("oneblock", 59L, "ob", "&cob", "OneBlock Clan", "OneBlock");
        assertEquals("[OneBlock] ob", ClanSelectMenu.buildPlainLabel(ref));
    }
}
