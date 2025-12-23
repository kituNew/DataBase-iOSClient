package ru.open.cu.student.dbms.util;

import java.time.Instant;

public final class Log {
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("dbms.log", "true"));

    private Log() {}

    public static void stage(String stage, Object obj) {
        if (!ENABLED) return;
        String ts = Instant.now().toString();
        String thread = Thread.currentThread().getName();
        System.out.println("[" + ts + "][" + thread + "][" + stage + "] " + String.valueOf(obj));
    }

    public static void info(String msg) {
        if (!ENABLED) return;
        String ts = Instant.now().toString();
        String thread = Thread.currentThread().getName();
        System.out.println("[" + ts + "][" + thread + "][INFO] " + msg);
    }

    public static void error(String msg, Throwable t) {
        String ts = Instant.now().toString();
        String thread = Thread.currentThread().getName();
        System.err.println("[" + ts + "][" + thread + "][ERROR] " + msg);
        if (t != null) t.printStackTrace(System.err);
    }
}
