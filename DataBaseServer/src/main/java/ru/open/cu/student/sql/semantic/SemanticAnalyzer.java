package ru.open.cu.student.sql.semantic;

import ru.open.cu.student.catalog.manager.CatalogManager;
import ru.open.cu.student.catalog.model.ColumnDefinition;
import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.index.CompareOp;
import ru.open.cu.student.memory.model.DataType;
import ru.open.cu.student.sql.ast.*;
import ru.open.cu.student.storage.Row;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SemanticAnalyzer {

    private final CatalogManager catalog;

    public SemanticAnalyzer(CatalogManager catalog) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    public QueryTree analyze(Statement stmt) {
        if (stmt instanceof CreateTableStmt ct) return analyzeCreateTable(ct);
        if (stmt instanceof InsertStmt ins) return analyzeInsert(ins);
        if (stmt instanceof SelectStmt sel) return analyzeSelect(sel);
        if (stmt instanceof CreateIndexStmt ci) return analyzeCreateIndex(ci);
        throw new IllegalArgumentException("Unsupported statement: " + stmt);
    }

    private QTCreateTable analyzeCreateTable(CreateTableStmt ct) {
        List<ColumnDefinition> cols = new ArrayList<>();
        for (CreateTableStmt.ColumnSpec c : ct.columns()) {
            DataType dt = mapType(c.typeName());
            cols.add(new ColumnDefinition(c.name(), dt, true));
        }
        return new QTCreateTable(ct.tableName(), cols);
    }

    private QTInsert analyzeInsert(InsertStmt ins) {
        TableDefinition table = catalog.getTable(ins.tableName());
        if (table == null) throw new IllegalArgumentException("Table not found: " + ins.tableName());
        if (ins.values().size() != table.getColumns().size()) {
            throw new IllegalArgumentException("Expected " + table.getColumns().size() + " values, got " + ins.values().size());
        }
        List<Object> values = new ArrayList<>();
        for (int i = 0; i < table.getColumns().size(); i++) {
            DataType dt = table.getColumns().get(i).getType();
            Object v = ins.values().get(i).value();
            values.add(coerce(v, dt));
        }
        return new QTInsert(table, new Row(values));
    }

    private QTSelect analyzeSelect(SelectStmt sel) {
        TableDefinition table = catalog.getTable(sel.tableName());
        if (table == null) throw new IllegalArgumentException("Table not found: " + sel.tableName());

        List<Integer> proj = new ArrayList<>();
        if (sel.star()) {
            for (int i = 0; i < table.getColumns().size(); i++) proj.add(i);
        } else {
            for (String c : sel.columns()) {
                int idx = table.columnIndex(c);
                if (idx < 0) throw new IllegalArgumentException("Unknown column: " + c);
                proj.add(idx);
            }
        }

        Predicate p = null;
        if (sel.where() != null) p = analyzePredicate(sel.where(), table);

        return new QTSelect(table, proj, p);
    }

    private QTCreateIndex analyzeCreateIndex(CreateIndexStmt ci) {
        TableDefinition table = catalog.getTable(ci.tableName());
        if (table == null) throw new IllegalArgumentException("Table not found: " + ci.tableName());
        int idx = table.columnIndex(ci.columnName());
        if (idx < 0) throw new IllegalArgumentException("Unknown column: " + ci.columnName());
        return new QTCreateIndex(ci.indexName(), table, table.getColumns().get(idx).getName());
    }

    private Predicate analyzePredicate(Expr expr, TableDefinition table) {
        if (expr instanceof AndExpr a) {
            return new PredAnd(analyzePredicate(a.left(), table), analyzePredicate(a.right(), table));
        }
        if (expr instanceof CompareExpr c) {
            int idx = table.columnIndex(c.column());
            if (idx < 0) throw new IllegalArgumentException("Unknown column in WHERE: " + c.column());
            DataType dt = table.getColumns().get(idx).getType();
            CompareOp op = mapOp(c.op());
            Object v = coerce(c.literal().value(), dt);
            return new PredCompare(idx, op, v);
        }
        throw new IllegalArgumentException("Unsupported WHERE expression: " + expr);
    }

    private static CompareOp mapOp(String op) {
        return switch (op) {
            case "=" -> CompareOp.EQ;
            case "!=" -> CompareOp.NEQ;
            case "<" -> CompareOp.LT;
            case "<=" -> CompareOp.LTE;
            case ">" -> CompareOp.GT;
            case ">=" -> CompareOp.GTE;
            default -> throw new IllegalArgumentException("Unknown operator: " + op);
        };
    }

    private static DataType mapType(String t) {
        String u = t.toUpperCase();
        return switch (u) {
            case "INT64", "BIGINT", "INT", "INTEGER", "LONG" -> DataType.INT64;
            case "VARCHAR", "TEXT", "STRING" -> DataType.VARCHAR;
            default -> throw new IllegalArgumentException("Unsupported type: " + t);
        };
    }

    private static Object coerce(Object v, DataType type) {
        if (v == null) return null;
        return switch (type) {
            case INT64 -> {
                if (v instanceof Long l) yield l;
                if (v instanceof Integer i) yield i.longValue();
                if (v instanceof String s) yield Long.parseLong(s);
                throw new IllegalArgumentException("Cannot coerce " + v + " to INT64");
            }
            case VARCHAR -> v.toString();
        };
    }
}
