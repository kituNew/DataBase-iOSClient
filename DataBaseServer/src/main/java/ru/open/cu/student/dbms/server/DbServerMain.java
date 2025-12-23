package ru.open.cu.student.dbms.server;

import ru.open.cu.student.dbms.DatabaseEngine;
import ru.open.cu.student.dbms.util.Log;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** TCP server that accepts SQL requests and returns text responses. */
public class DbServerMain {

    public static void main(String[] args) throws Exception {
        String db = arg(args, "--db", "./dbdata");
        int port = Integer.parseInt(arg(args, "--port", "54321"));
        int pool = Integer.parseInt(arg(args, "--pool", "32"));

        Path dbRoot = Path.of(db);

        try (DatabaseEngine engine = new DatabaseEngine(dbRoot, pool);
             ServerSocket server = new ServerSocket(port)) {

            Log.info("Server started on port " + port);
            ExecutorService sessions = Executors.newCachedThreadPool();

            while (true) {
                Socket socket = server.accept();
                sessions.submit(new BackendSession(socket, engine));
            }
        }
    }

    private static String arg(String[] args, String key, String def) {
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].equals(key)) return args[i + 1];
        }
        return def;
    }
}
