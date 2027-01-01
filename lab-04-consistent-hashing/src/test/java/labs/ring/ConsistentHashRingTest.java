package labs.ring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConsistentHashRingTest {
    private static final int KEYS = 100_000;

    private static Router ring(int vnodes, int nodes) {
        Router r = new ConsistentHashRing(Hasher.MD5, vnodes);
        for (int n = 0; n < nodes; n++) {
            r.addNode("node-" + n);
        }
        return r;
    }

    private static String[] owners(Router r) {
        String[] owners = new String[KEYS];
        for (int i = 0; i < KEYS; i++) {
            owners[i] = r.nodeFor("user:" + i);
        }
        return owners;
    }

    @Test
    void wrapsAroundPastTheLastPoint() {
        Map<String, Long> positions = Map.of("a#0", 100L, "b#0", 200L, "k1", 150L, "k2", 200L, "k3", 300L);
        Router r = new ConsistentHashRing(positions::get, 1);
        r.addNode("a");
        r.addNode("b");
        assertEquals("b", r.nodeFor("k1"));        // next point clockwise
        assertEquals("b", r.nodeFor("k2"));        // exactly on a point
        assertEquals("a", r.nodeFor("k3"));        // past the last point: back to the first
    }

    @Test
    void aJoinMovesKeysOnlyToTheNewNode() {
        Router r = ring(256, 10);
        String[] before = owners(r);
        r.addNode("node-10");
        String[] after = owners(r);
        int moved = 0;
        for (int i = 0; i < KEYS; i++) {
            if (!before[i].equals(after[i])) {
                assertEquals("node-10", after[i], "user:" + i + " moved between old nodes");
                moved++;
            }
        }
        assertTrue(moved > KEYS * 0.05 && moved < KEYS * 0.13, moved + " keys moved");
    }

    @Test
    void aLeaveMovesOnlyTheLeavingNodesKeys() {
        Router r = ring(256, 10);
        String[] before = owners(r);
        r.removeNode("node-3");
        String[] after = owners(r);
        for (int i = 0; i < KEYS; i++) {
            assertNotEquals("node-3", after[i]);
            if (!before[i].equals(after[i])) {
                assertEquals("node-3", before[i], "user:" + i + " moved but its node stayed");
            }
        }
    }

    @Test
    void virtualNodesBalanceTheLoad() {
        Router r = ring(256, 10);
        Map<String, Integer> load = new HashMap<>();
        for (String owner : owners(r)) {
            load.merge(owner, 1, Integer::sum);
        }
        int busiest = load.values().stream().mapToInt(Integer::intValue).max().orElseThrow();
        assertEquals(10, load.size());
        assertTrue(busiest < 1.25 * KEYS / 10, "busiest node has " + busiest);
    }
}
