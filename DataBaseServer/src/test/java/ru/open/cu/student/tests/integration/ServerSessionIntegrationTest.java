package ru.open.cu.student.tests.integration;

import ru.open.cu.student.dbms.DatabaseEngine;
import ru.open.cu.student.dbms.protocol.WireProtocol;
import ru.open.cu.student.dbms.server.BackendSession;
import ru.open.cu.student.tests.framework.Assertions;
import ru.open.cu.student.tests.framework.Test;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;

public class ServerSessionIntegrationTest {

    @Test("TCP session handles PING and @json SQL")
    public void testSessionPingAndJson() throws Exception {
        Path dir = Files.createTempDirectory("dbms-server-it-");
        try (DatabaseEngine engine = new DatabaseEngine(dir, 4);
             ServerSocket ss = new ServerSocket(0)) {

            int port = ss.getLocalPort();

            Thread accept = new Thread(() -> {
                try {
                    Socket s = ss.accept();
                    new BackendSession(s, engine).run();
                } catch (Exception e) {
                    // test thread
                    e.printStackTrace();
                }
            });
            accept.start();

            try (Socket client = new Socket("127.0.0.1", port);
                 DataInputStream in = new DataInputStream(new BufferedInputStream(client.getInputStream()));
                 DataOutputStream out = new DataOutputStream(new BufferedOutputStream(client.getOutputStream()))) {

                WireProtocol.writeFrame(out, "PING");
                String pong = WireProtocol.readFrame(in);
                Assertions.assertEquals("PONG\n", pong);

                WireProtocol.writeFrame(out, "@json CREATE TABLE users (id INT64, name VARCHAR);");
                String r1 = WireProtocol.readFrame(in);
                Assertions.assertContains(r1, "\"ok\":true");

                WireProtocol.writeFrame(out, "@json INSERT INTO users VALUES (1, 'Alice');");
                String r2 = WireProtocol.readFrame(in);
                Assertions.assertContains(r2, "\"ok\":true");

                WireProtocol.writeFrame(out, "@json SELECT * FROM users WHERE id = 1;");
                String r3 = WireProtocol.readFrame(in);
                Assertions.assertContains(r3, "\"ok\":true");
                Assertions.assertContains(r3, "\"rowsCount\":1");

                WireProtocol.writeFrame(out, "QUIT");
                String bye = WireProtocol.readFrame(in);
                Assertions.assertEquals("BYE\n", bye);
            }

            accept.join(2000);
        }
    }
}
