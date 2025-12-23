package ru.open.cu.student.sql.exec;

import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.index.BTreeIndex;
import ru.open.cu.student.index.CompareOp;
import ru.open.cu.student.storage.Row;
import ru.open.cu.student.storage.TID;

import java.util.Iterator;
import java.util.List;
import java.util.Optional;

public class IndexScanExecutor implements Executor {

    private final ExecutionContext ctx;
    private final TableDefinition table;
    private final String columnName;
    private final int columnIndex;
    private final CompareOp op;
    private final Object value;

    private Iterator<TID> it;

    public IndexScanExecutor(ExecutionContext ctx, TableDefinition table, String columnName, int columnIndex, CompareOp op, Object value) {
        this.ctx = ctx;
        this.table = table;
        this.columnName = columnName;
        this.columnIndex = columnIndex;
        this.op = op;
        this.value = value;
    }

    @Override
    public void open() {
        BTreeIndex idx = ctx.indexManager().getIndex(table.getName(), columnName);
        if (idx == null) {
            // fallback: behave like empty
            it = List.<TID>of().iterator();
            return;
        }
        List<TID> tids = (op == CompareOp.EQ) ? idx.searchEquals(value) : idx.searchRange(op, value);
        it = tids.iterator();
    }

    @Override
    public Optional<Row> next() {
        if (it == null) throw new IllegalStateException("Executor not opened");
        if (!it.hasNext()) return Optional.empty();
        TID tid = it.next();
        byte[] bytes = ctx.tableHeap().fetch(table, tid);
        Row row = ctx.rowSerializer().deserialize(bytes, table);
        return Optional.of(row);
    }

    @Override
    public void close() {
        it = null;
    }
}
