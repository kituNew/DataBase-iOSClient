package ru.open.cu.student.sql.exec;

import ru.open.cu.student.storage.Row;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProjectExecutor implements Executor {

    private final Executor child;
    private final List<Integer> projection;

    public ProjectExecutor(Executor child, List<Integer> projection) {
        this.child = child;
        this.projection = projection;
    }

    @Override
    public void open() {
        child.open();
    }

    @Override
    public Optional<Row> next() {
        Optional<Row> r = child.next();
        if (r.isEmpty()) return r;
        List<Object> vals = new ArrayList<>(projection.size());
        for (int idx : projection) vals.add(r.get().get(idx));
        return Optional.of(new Row(vals));
    }

    @Override
    public void close() {
        child.close();
    }
}
