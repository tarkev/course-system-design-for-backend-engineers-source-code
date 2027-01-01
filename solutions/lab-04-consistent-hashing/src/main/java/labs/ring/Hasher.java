package labs.ring;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Maps a string to a position on the ring, a 64-bit number. */
public interface Hasher {
    long hash(String s);

    /** The first 8 bytes of MD5: well mixed, the same on every machine. */
    Hasher MD5 = s -> {
        try {
            byte[] d = MessageDigest.getInstance("MD5").digest(s.getBytes(StandardCharsets.UTF_8));
            long h = 0;
            for (int i = 0; i < 8; i++) {
                h = (h << 8) | (d[i] & 0xff);
            }
            return h;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    };

    /** Java's String.hashCode: fast, 32 bits, and similar strings get similar numbers. */
    Hasher JAVA = s -> (long) s.hashCode();

    static Hasher named(String name) {
        return switch (name) {
            case "md5" -> MD5;
            case "java" -> JAVA;
            default -> throw new IllegalArgumentException("HASH must be md5 or java");
        };
    }
}
