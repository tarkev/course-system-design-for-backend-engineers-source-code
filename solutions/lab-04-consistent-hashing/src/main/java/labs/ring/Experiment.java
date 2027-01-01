package labs.ring;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Measures key movement and balance for modulo hashing and for rings with virtual nodes. */
public class Experiment {
    static final int KEYS = 1_000_000;
    static final int NODES = 10;

    public static void main(String[] args) {
        String hashName = System.getenv().getOrDefault("HASH", "md5");
        Hasher hasher = Hasher.named(hashName);
        String[] keys = new String[KEYS];
        for (int i = 0; i < KEYS; i++) {
            keys[i] = "user:" + i;
        }
        System.out.printf("Hash %s, %,d keys, %d nodes%n%n", hashName, KEYS, NODES);

        System.out.println("1. Add node-10: keys that move (ideal 1/11 = 9.1%)");
        System.out.printf("%-16s %8s %14s%n", "router", "moved", "to new node");
        join("modulo", () -> new ModuloRouter(hasher), keys);
        for (int v : new int[] {1, 16, 256}) {
            join("ring, " + v + " vnode" + (v == 1 ? "" : "s"), () -> new ConsistentHashRing(hasher, v), keys);
        }

        System.out.println();
        System.out.println("2. Keys per node, as a multiple of the average");
        System.out.printf("%-16s %8s %8s%n", "vnodes", "busiest", "idlest");
        for (int v : new int[] {1, 16, 64, 256}) {
            Map<String, Integer> load = count(withNodes(new ConsistentHashRing(hasher, v)), keys);
            double avg = (double) KEYS / NODES;
            int max = load.values().stream().mapToInt(Integer::intValue).max().orElse(0);
            int min = load.size() < NODES ? 0 : load.values().stream().mapToInt(Integer::intValue).min().orElse(0);
            System.out.printf("%-16d %7.2fx %7.2fx%n", v, max / avg, min / avg);
        }

        System.out.println();
        System.out.println("3. Remove the busiest node: where its keys go");
        System.out.printf("%-16s %8s %10s %17s %15s%n", "vnodes", "moved", "receivers", "largest receiver", "busiest after");
        for (int v : new int[] {1, 256}) {
            remove(v, hasher, keys);
        }
    }

    private static Router withNodes(Router router) {
        for (int n = 0; n < NODES; n++) {
            router.addNode("node-" + n);
        }
        return router;
    }

    private static String[] assign(Router router, String[] keys) {
        String[] owners = new String[keys.length];
        for (int i = 0; i < keys.length; i++) {
            owners[i] = router.nodeFor(keys[i]);
        }
        return owners;
    }

    private static Map<String, Integer> count(Router router, String[] keys) {
        Map<String, Integer> load = new HashMap<>();
        for (String key : keys) {
            load.merge(router.nodeFor(key), 1, Integer::sum);
        }
        return load;
    }

    private static void join(String name, Supplier<Router> make, String[] keys) {
        Router router = withNodes(make.get());
        String[] before = assign(router, keys);
        router.addNode("node-10");
        String[] after = assign(router, keys);
        int moved = 0;
        int toNew = 0;
        for (int i = 0; i < keys.length; i++) {
            if (!before[i].equals(after[i])) {
                moved++;
                if (after[i].equals("node-10")) {
                    toNew++;
                }
            }
        }
        System.out.printf("%-16s %7.1f%% %13.1f%%%n", name, 100.0 * moved / keys.length,
                moved == 0 ? 0 : 100.0 * toNew / moved);
    }

    private static void remove(int vnodes, Hasher hasher, String[] keys) {
        Router router = withNodes(new ConsistentHashRing(hasher, vnodes));
        Map<String, Integer> load = count(router, keys);
        String busiest = load.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
        String[] before = assign(router, keys);
        router.removeNode(busiest);
        String[] after = assign(router, keys);
        Map<String, Integer> receivers = new HashMap<>();
        int moved = 0;
        for (int i = 0; i < keys.length; i++) {
            if (!before[i].equals(after[i])) {
                moved++;
                receivers.merge(after[i], 1, Integer::sum);
            }
        }
        int largest = receivers.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        int maxAfter = count(router, keys).values().stream().mapToInt(Integer::intValue).max().orElse(0);
        double avgAfter = (double) keys.length / (NODES - 1);
        System.out.printf("%-16d %7.1f%% %10d %16.1f%% %14.2fx%n", vnodes, 100.0 * moved / keys.length,
                receivers.size(), moved == 0 ? 0 : 100.0 * largest / moved, maxAfter / avgAfter);
    }
}
