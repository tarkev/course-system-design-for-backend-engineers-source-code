package labs.cache;

public record Product(long id, String name, long priceCents) {

    /** Cache format: id|name|priceCents. */
    String encode() {
        return id + "|" + name + "|" + priceCents;
    }

    static Product decode(String value) {
        String[] parts = value.split("\\|");
        return new Product(Long.parseLong(parts[0]), parts[1], Long.parseLong(parts[2]));
    }
}
