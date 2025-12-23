package ru.open.cu.student.sql.plan;

import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.storage.Row;

public record LInsert(TableDefinition table, Row row) implements LogicalPlan {
}
