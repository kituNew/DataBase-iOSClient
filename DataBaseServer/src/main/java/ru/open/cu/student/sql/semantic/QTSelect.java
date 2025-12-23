package ru.open.cu.student.sql.semantic;

import ru.open.cu.student.catalog.model.TableDefinition;

import java.util.List;

public record QTSelect(TableDefinition table, List<Integer> projection, Predicate predicate) implements QueryTree {
}
