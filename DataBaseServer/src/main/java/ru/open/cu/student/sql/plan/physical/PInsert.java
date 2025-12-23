package ru.open.cu.student.sql.plan.physical;

import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.storage.Row;

public record PInsert(TableDefinition table, Row row) implements PhysicalPlan {
}
