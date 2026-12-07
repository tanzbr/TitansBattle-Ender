package me.roinujnosde.titansbattle.clans;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RemoteClanRefTest {
    @Test
    void lockKeyCombinesGroupIdAndClanId() {
        RemoteClanRef ref = new RemoteClanRef("survival", 42L, "abc", "&cabc", "Alpha", "Survival");
        assertEquals("survival:42", ref.lockKey());
    }

    @Test
    void equalityIgnoresDisplaySnapshots() {
        RemoteClanRef a = new RemoteClanRef("survival", 42L, "abc", "&cabc", "Alpha", "Survival");
        RemoteClanRef b = new RemoteClanRef("survival", 42L, "xyz", "&axyz", "Beta", "Survival");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void differentGroupIdsAreNotEqual() {
        RemoteClanRef a = new RemoteClanRef("survival", 42L, "abc", "abc", "A", "Survival");
        RemoteClanRef b = new RemoteClanRef("oneblock", 42L, "abc", "abc", "A", "OneBlock");
        assertNotEquals(a, b);
    }
}
