package ru.open.cu.student.tests.integration;

import ru.open.cu.student.dbms.DatabaseEngine;
import ru.open.cu.student.tests.framework.Assertions;
import ru.open.cu.student.tests.framework.Test;

import java.nio.file.Files;
import java.nio.file.Path;

public class PersistenceIntegrationTest {

    @Test("table and inserted data survive engine restart")
    public void testPersistentStorageAcrossRestart() throws Exception {
        Path dir = Files.createTempDirectory("dbms-persist-");

        try (DatabaseEngine engine = new DatabaseEngine(dir, 4)) {
            engine.execute("CREATE TABLE users (id INT64, name VARCHAR);");
            engine.execute("INSERT INTO users VALUES (1, 'Alice');");
            engine.execute("INSERT INTO users VALUES (2, 'Bob');");
        }

        try (DatabaseEngine engine2 = new DatabaseEngine(dir, 4)) {
            String out = engine2.execute("SELECT * FROM users WHERE id = 2;");
            Assertions.assertContains(out, "ROWS: 1");
            Assertions.assertContains(out, "Bob");
        }
    }
}
