package labs.ring;

/** Decides which node owns a key. */
public interface Router {
    String nodeFor(String key);

    void addNode(String node);

    void removeNode(String node);
}
