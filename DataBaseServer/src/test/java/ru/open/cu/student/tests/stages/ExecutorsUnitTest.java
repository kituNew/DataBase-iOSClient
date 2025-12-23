package ru.open.cu.student.tests.stages;

import ru.open.cu.student.sql.exec.Executor;
import ru.open.cu.student.sql.exec.FilterExecutor;
import ru.open.cu.student.sql.exec.ProjectExecutor;
import ru.open.cu.student.sql.semantic.PredCompare;
import ru.open.cu.student.index.CompareOp;
import ru.open.cu.student.storage.Row;
import ru.open.cu.student.tests.framework.Assertions;
import ru.open.cu.student.tests.framework.Test;

import java.util.List;
import java.util.Optional;

public class ExecutorsUnitTest {

    @Test("FilterExecutor filters rows by predicate")
    public void testFilter() {
        Executor child = new DummyExecutor(List.of(
                new Row(List.of(1L, "Alice")),
                new Row(List.of(2L, "Bob")),
                new Row(List.of(3L, "Carol"))
        ));

        FilterExecutor f = new FilterExecutor(child, new PredCompare(0, CompareOp.EQ, 2L));
        f.open();
        Optional<Row> r1 = f.next();
        Optional<Row> r2 = f.next();
        f.close();

        Assertions.assertTrue(r1.isPresent(), "Expected one row");
        Assertions.assertEquals(2L, r1.get().get(0));
        Assertions.assertEquals("Bob", r1.get().get(1));
        Assertions.assertTrue(r2.isEmpty(), "Expected only one row");
    }

    @Test("ProjectExecutor keeps only requested columns")
    public void testProject() {
        Executor child = new DummyExecutor(List.of(
                new Row(List.of(1L, "Alice"))
        ));

        ProjectExecutor p = new ProjectExecutor(child, List.of(1));
        p.open();
        Optional<Row> r1 = p.next();
        Optional<Row> r2 = p.next();
        p.close();

        Assertions.assertTrue(r1.isPresent());
        Assertions.assertEquals(List.of("Alice"), r1.get().values());
        Assertions.assertTrue(r2.isEmpty());
    }

    private static final class DummyExecutor implements Executor {
        private final List<Row> rows;
        private int i;

        DummyExecutor(List<Row> rows) {
            this.rows = rows;
        }

        @Override
        public void open() {
            i = 0;
        }

        @Override
        public Optional<Row> next() {
            if (i >= rows.size()) return Optional.empty();
            return Optional.of(rows.get(i++));
        }

        @Override
        public void close() {
            // no-op
        }
    }
}
