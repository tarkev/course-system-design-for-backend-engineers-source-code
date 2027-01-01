package labs.saga;

/** One checkout. Workflow input must be serializable and must not change once started. */
public record Order(String id, String sku, int quantity, long amountCents, String address, int holdSeconds) {
}
