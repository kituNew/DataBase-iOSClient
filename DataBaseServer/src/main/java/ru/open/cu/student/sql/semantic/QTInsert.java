package ru.open.cu.student.sql.semantic;

import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.storage.Row;

public record QTInsert(TableDefinition table, Row row) implements QueryTree {
}
