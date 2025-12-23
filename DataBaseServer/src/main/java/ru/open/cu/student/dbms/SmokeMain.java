package ru.open.cu.student.dbms;

import java.nio.file.Path;

/** Small local runner without TCP (useful for quick checks). */
public class SmokeMain {
    public static void main(String[] args) {
        try (DatabaseEngine engine = new DatabaseEngine(Path.of("./dbdata_smoke"), 16)) {
            System.out.println(engine.execute("CREATE TABLE users (id INT64, name VARCHAR);"));
            System.out.println(engine.execute("INSERT INTO users VALUES (1, 'Alice');"));
            System.out.println(engine.execute("INSERT INTO users VALUES (2, 'Bob');"));
            System.out.println(engine.execute("SELECT * FROM users WHERE id = 2;"));
            System.out.println(engine.execute("CREATE INDEX idx_users_id ON users(id);"));
            System.out.println(engine.execute("SELECT * FROM users WHERE id = 2;"));
        }
    }
}
