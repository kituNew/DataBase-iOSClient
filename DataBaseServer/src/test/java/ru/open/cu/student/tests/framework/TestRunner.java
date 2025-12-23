package ru.open.cu.student.tests.framework;

import ru.open.cu.student.tests.integration.*;
import ru.open.cu.student.tests.stages.*;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

public final class TestRunner {
    private TestRunner() {}

    public static void main(String[] args) throws Exception {
        List<Class<?>> classes = List.of(
                LexerStageTest.class,
                ParserStageTest.class,
                SemanticStageTest.class,
                PlannerStageTest.class,
                OptimizerStageTest.class,
                ExecutorFactoryStageTest.class,
                ExecutorsUnitTest.class,
                StorageStageTest.class,
                BufferPoolStageTest.class,
                WireProtocolStageTest.class,
                ServerSessionIntegrationTest.class,
                EndToEndIntegrationTest.class,
                PersistenceIntegrationTest.class
        );

        int passed = 0;
        int failed = 0;
        List<String> failures = new ArrayList<>();

        for (Class<?> cls : classes) {
            Object instance = null;
            try {
                instance = cls.getDeclaredConstructor().newInstance();
            } catch (NoSuchMethodException ignored) {
                // allow only static tests
            }

            for (Method m : cls.getDeclaredMethods()) {
                if (!m.isAnnotationPresent(Test.class)) continue;
                m.setAccessible(true);
                String name = cls.getSimpleName() + "." + m.getName();
                try {
                    if (Modifier.isStatic(m.getModifiers())) {
                        m.invoke(null);
                    } else {
                        if (instance == null) instance = cls.getDeclaredConstructor().newInstance();
                        m.invoke(instance);
                    }
                    passed++;
                    System.out.println("[PASS] " + name);
                } catch (Throwable t) {
                    failed++;
                    Throwable cause = (t.getCause() != null) ? t.getCause() : t;
                    String msg = "[FAIL] " + name + " -> " + cause.getClass().getSimpleName() + ": " + cause.getMessage();
                    failures.add(msg);
                    System.err.println(msg);
                }
            }
        }

        System.out.println();
        System.out.println("Tests: " + (passed + failed) + ", passed=" + passed + ", failed=" + failed);
        if (!failures.isEmpty()) {
            System.out.println("Failures:");
            for (String f : failures) System.out.println("  " + f);
        }
        if (failed > 0) System.exit(1);
    }
}
