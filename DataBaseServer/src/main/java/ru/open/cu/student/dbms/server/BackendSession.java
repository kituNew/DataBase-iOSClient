package ru.open.cu.student.dbms.server;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.Objects;

import ru.open.cu.student.dbms.DatabaseEngine;
import ru.open.cu.student.dbms.protocol.WireProtocol;
import ru.open.cu.student.dbms.util.Log;

public class BackendSession implements Runnable {

    private final Socket socket;
    private final DatabaseEngine engine;

    public BackendSession(Socket socket, DatabaseEngine engine) {
        this.socket = Objects.requireNonNull(socket, "socket");
        this.engine = Objects.requireNonNull(engine, "engine");
    }

    @Override
    public void run() {
        String remote = socket.getRemoteSocketAddress().toString();
        Thread.currentThread().setName("session-" + remote);
        Log.info("Accepted " + remote);

        try (socket;
             DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
             DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()))) {

            while (true) {
                String payload = WireProtocol.readFrame(in);
                if (payload == null) {
                    Log.info("Disconnected " + remote);
                    return;
                }

                payload = payload.trim();
                if (payload.equalsIgnoreCase("QUIT") || payload.equalsIgnoreCase("EXIT")) {
                    WireProtocol.writeFrame(out, "BYE\n");
                    return;
                }

                if (payload.equalsIgnoreCase("PING")) {
                    WireProtocol.writeFrame(out, "PONG\n");
                    continue;
                }

                boolean json = startsWithIgnoreCase(payload, "@json");
                String sql = payload;
                if (json) {
                    sql = payload.substring(5).trim();
                    if (sql.isEmpty()) {
                        WireProtocol.writeFrame(out, "{\"ok\":false,\"error\":{\"message\":\"empty query\"}}\n");
                        continue;
                    }
                }

                String result = json ? engine.executeJson(sql) : engine.execute(sql);
                WireProtocol.writeFrame(out, result);
            }
        } catch (IOException e) {
            Log.error("IO error in session " + remote, e);
        } catch (Throwable t) {
            Log.error("Fatal session error " + remote, t);
        }
    }

    private static boolean startsWithIgnoreCase(String s, String prefix) {
        if (s == null || prefix == null) return false;
        if (s.length() < prefix.length()) return false;
        return s.regionMatches(true, 0, prefix, 0, prefix.length());
    }
}
