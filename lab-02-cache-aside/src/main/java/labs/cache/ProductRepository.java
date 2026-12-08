package labs.cache;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ProductRepository {
    static final String LOADS = "stats:db_loads";

    private static final RowMapper<Product> ROW =
            (rs, n) -> new Product(rs.getLong("id"), rs.getString("name"), rs.getLong("price_cents"));

    private final JdbcTemplate jdbc;
    private final StringRedisTemplate redis;
    private final double delaySeconds;

    public ProductRepository(JdbcTemplate jdbc, StringRedisTemplate redis,
                             @Value("${product.load-delay}") double delaySeconds) {
        this.jdbc = jdbc;
        this.redis = redis;
        this.delaySeconds = delaySeconds;
    }

    /** The expensive read: pg_sleep stands in for a slow query, 200 ms by default. */
    public Product load(long id) {
        redis.opsForValue().increment(LOADS);
        return jdbc.queryForObject(
                "SELECT id, name, price_cents, pg_sleep(?) FROM products WHERE id = ?", ROW, delaySeconds, id);
    }

    public List<Product> loadAll() {
        return jdbc.query("SELECT id, name, price_cents FROM products", ROW);
    }
}
