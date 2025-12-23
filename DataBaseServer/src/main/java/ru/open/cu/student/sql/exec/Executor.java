package ru.open.cu.student.sql.exec;

import ru.open.cu.student.storage.Row;

import java.util.Optional;

public interface Executor {
    void open();
    Optional<Row> next();
    void close();
}
