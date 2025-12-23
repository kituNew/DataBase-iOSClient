package ru.open.cu.student.sql.exec;

import ru.open.cu.student.sql.semantic.Predicate;
import ru.open.cu.student.storage.Row;

import java.util.Optional;

public class FilterExecutor implements Executor {

    private final Executor child;
    private final Predicate predicate;

    public FilterExecutor(Executor child, Predicate predicate) {
        this.child = child;
        this.predicate = predicate;
    }

    @Override
    public void open() {
        child.open();
    }

    @Override
    public Optional<Row> next() {
        while (true) {
            Optional<Row> r = child.next();
            if (r.isEmpty()) return r;
            if (PredicateEvaluator.eval(predicate, r.get())) return r;
        }
    }

    @Override
    public void close() {
        child.close();
    }
}
