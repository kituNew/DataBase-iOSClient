package ru.open.cu.student.sql.plan;

import ru.open.cu.student.sql.semantic.*;

import java.util.Objects;

public class Planner {

    public LogicalPlan plan(QueryTree qt) {
        Objects.requireNonNull(qt, "qt");
        if (qt instanceof QTCreateTable ct) {
            return new LCreateTable(ct.tableName(), ct.columns());
        }
        if (qt instanceof QTInsert ins) {
            return new LInsert(ins.table(), ins.row());
        }
        if (qt instanceof QTCreateIndex ci) {
            return new LCreateIndex(ci.indexName(), ci.table(), ci.columnName());
        }
        if (qt instanceof QTSelect sel) {
            LogicalNode node = new LSeqScan(sel.table());
            if (sel.predicate() != null) {
                node = new LFilter(sel.predicate(), node);
            }
            node = new LProject(sel.projection(), node);
            return new LSelectRoot(node);
        }
        throw new IllegalArgumentException("Unsupported query tree: " + qt);
    }
}
