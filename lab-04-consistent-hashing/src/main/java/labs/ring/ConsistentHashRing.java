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
        // TODO (step 2): put the node at vnodes points, hashed from node + "#" + i.
        throw new UnsupportedOperationException("addNode: step 2");
    }

    @Override
    public void removeNode(String node) {
        // TODO (step 2): remove the node's points, and only its points.
        throw new UnsupportedOperationException("removeNode: step 2");
    }

    @Override
    public String nodeFor(String key) {
        // TODO (step 2): the owner of the first point at or after hash(key), wrapping
        // around to the first point on the ring.
        throw new UnsupportedOperationException("nodeFor: step 2");
    }
}
