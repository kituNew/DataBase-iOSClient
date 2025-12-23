package ru.open.cu.student.tests.framework;

import java.util.Objects;

public final class Assertions {
    private Assertions() {}

    public static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    public static void assertTrue(boolean cond) {
        assertTrue(cond, "Expected condition to be true");
    }

    public static void assertFalse(boolean cond, String msg) {
        if (cond) throw new AssertionError(msg);
    }

    public static void assertEquals(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("Expected: " + expected + " but was: " + actual);
        }
    }

    public static void assertNotNull(Object v, String msg) {
        if (v == null) throw new AssertionError(msg);
    }

    public static void assertNotNull(Object v) {
        assertNotNull(v, "Expected non-null");
    }

    public static void assertContains(String haystack, String needle) {
        if (haystack == null || !haystack.contains(needle)) {
            throw new AssertionError("Expected to contain '" + needle + "' but got: " + haystack);
        }
    }

    public static <T extends Throwable> T assertThrows(Class<T> cls, ThrowingRunnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            if (cls.isInstance(t)) return cls.cast(t);
            throw new AssertionError("Expected exception " + cls.getName() + " but got " + t.getClass().getName(), t);
        }
        throw new AssertionError("Expected exception " + cls.getName() + " but nothing thrown");
    }

    @FunctionalInterface
    public interface ThrowingRunnable {
        void run() throws Throwable;
    }
}
