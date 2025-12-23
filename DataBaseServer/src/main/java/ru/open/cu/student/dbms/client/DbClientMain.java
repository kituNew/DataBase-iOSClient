package ru.open.cu.student.dbms.client;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.InputStreamReader;
import java.net.Socket;

import ru.open.cu.student.dbms.protocol.WireProtocol;

public class DbClientMain {

    public static void main(String[] args) throws Exception {
        String host = arg(args, "--host", "127.0.0.1");
        int port = Integer.parseInt(arg(args, "--port", "54321"));

        try (Socket socket = new Socket(host, port);
             DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
             DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
             BufferedReader console = new BufferedReader(new InputStreamReader(System.in))) {

            System.out.println("Connected to " + host + ":" + port);
            System.out.println("Enter SQL ending with ';'. Commands: \\q to quit.");

            StringBuilder buf = new StringBuilder();
            while (true) {
                System.out.print(buf.isEmpty() ? "db> " : "...> ");
                String line = console.readLine();
                if (line == null) return;
                line = line.trim();
                if (line.equals("\\q")) {
                    WireProtocol.writeFrame(out, "QUIT");
                    String bye = WireProtocol.readFrame(in);
                    if (bye != null) System.out.print(bye);
                    return;
                }
                if (line.isEmpty()) continue;
                buf.append(line).append(' ');
                if (line.contains(";")) {
                    String sql = buf.toString();
                    buf.setLength(0);
                    WireProtocol.writeFrame(out, sql);
                    String resp = WireProtocol.readFrame(in);
                    if (resp == null) {
                        System.out.println("Server closed connection");
                        return;
                    }
                    System.out.print(resp);
                }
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
