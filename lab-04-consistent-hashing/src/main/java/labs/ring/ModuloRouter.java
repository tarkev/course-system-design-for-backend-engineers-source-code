package labs.ring;

import java.util.ArrayList;
import java.util.List;

/** hash(key) mod N: perfectly simple, until N changes. */
public class ModuloRouter implements Router {
    private final List<String> nodes = new ArrayList<>();
    private final Hasher hasher;

    public ModuloRouter(Hasher hasher) {
        this.hasher = hasher;
    }

    @Override
    public String nodeFor(String key) {
        return nodes.get((int) Math.floorMod(hasher.hash(key), (long) nodes.size()));
    }

    @Override
    public void addNode(String node) {
        nodes.add(node);
    }

    @Override
    public void removeNode(String node) {
        nodes.remove(node);
    }
}
