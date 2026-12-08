package labs.ring;

import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/** Each node sits at vnodes points on the ring; a key belongs to the next point clockwise. */
public class ConsistentHashRing implements Router {
    private final NavigableMap<Long, String> ring = new TreeMap<>();
    private final Hasher hasher;
    private final int vnodes;

    public ConsistentHashRing(Hasher hasher, int vnodes) {
        this.hasher = hasher;
        this.vnodes = vnodes;
    }

    @Override
    public void addNode(String node) {
        for (int i = 0; i < vnodes; i++) {
            ring.put(hasher.hash(node + "#" + i), node);
        }
    }

    @Override
    public void removeNode(String node) {
        for (int i = 0; i < vnodes; i++) {
            ring.remove(hasher.hash(node + "#" + i), node);
        }
    }

    @Override
    public String nodeFor(String key) {
        if (ring.isEmpty()) {
            throw new IllegalStateException("no nodes");
        }
        Map.Entry<Long, String> next = ring.ceilingEntry(hasher.hash(key));
        return (next != null ? next : ring.firstEntry()).getValue();   // past the last point: wrap around
    }
}
