package labs.saga;

import com.zaxxer.hikari.HikariDataSource;

final class Db {
    private Db() {
    }

    static HikariDataSource connect() {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(System.getenv().getOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/shop"));
        ds.setUsername("shop");
        ds.setPassword("shop");
        ds.setMaximumPoolSize(20);
        return ds;
    }

    static String env(String name, String fallback) {
        return System.getenv().getOrDefault(name, fallback);
    }
}
