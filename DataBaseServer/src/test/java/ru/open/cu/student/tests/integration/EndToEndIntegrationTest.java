package ru.open.cu.student.tests.integration;

import ru.open.cu.student.dbms.DatabaseEngine;
import ru.open.cu.student.tests.framework.Assertions;
import ru.open.cu.student.tests.framework.Test;

import java.nio.file.Files;
import java.nio.file.Path;

public class EndToEndIntegrationTest {

    @Test("end-to-end pipeline works and optimizer switches to index scan")
    public void testE2EAndIndexUsage() throws Exception {
        Path dir = Files.createTempDirectory("dbms-e2e-");
        try (DatabaseEngine engine = new DatabaseEngine(dir, 8)) {
            String r0 = engine.execute("CREATE TABLE users (id INT64, name VARCHAR);");
            Assertions.assertTrue(!r0.startsWith("ERROR"), "CREATE TABLE failed: " + r0);

            for (int i = 1; i <= 50; i++) {
                String ins = engine.execute("INSERT INTO users VALUES (" + i + ", 'u" + i + "');");
                Assertions.assertTrue(!ins.startsWith("ERROR"), "INSERT failed: " + ins);
                Assertions.assertContains(ins, "INSERTED");
            }

            String before = engine.execute("SELECT * FROM users WHERE id = 25;");
            Assertions.assertContains(before, "ROWS: 1");
            Assertions.assertContains(before, "SCAN: SEQ");

            String idx = engine.execute("CREATE INDEX idx_users_id ON users (id);");
            Assertions.assertTrue(!idx.startsWith("ERROR"), "CREATE INDEX failed: " + idx);

            String after = engine.execute("SELECT * FROM users WHERE id = 25;");
            Assertions.assertContains(after, "ROWS: 1");
            Assertions.assertContains(after, "SCAN: INDEX");
        }
    }
}
