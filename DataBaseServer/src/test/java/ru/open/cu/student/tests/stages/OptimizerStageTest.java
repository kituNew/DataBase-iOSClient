package ru.open.cu.student.tests.stages;

import ru.open.cu.student.catalog.manager.impl.PersistentCatalogManager;
import ru.open.cu.student.catalog.model.ColumnDefinition;
import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.index.IndexManager;
import ru.open.cu.student.index.IndexType;
import ru.open.cu.student.memory.buffer.BufferPoolManager;
import ru.open.cu.student.memory.buffer.DefaultBufferPoolManager;
import ru.open.cu.student.memory.manager.HeapPageFileManager;
import ru.open.cu.student.memory.manager.PageFileManager;
import ru.open.cu.student.memory.replacer.impl.LruReplacer;
import ru.open.cu.student.sql.lexer.SqlLexer;
import ru.open.cu.student.sql.parser.SqlParser;
import ru.open.cu.student.sql.plan.*;
import ru.open.cu.student.sql.plan.physical.*;
import ru.open.cu.student.sql.semantic.*;
import ru.open.cu.student.storage.*;
import ru.open.cu.student.tests.framework.Assertions;
import ru.open.cu.student.tests.framework.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class OptimizerStageTest {

    @Test("uses IndexScan when index exists")
    public void testIndexScanChosen() throws Exception {
        Path dir = Files.createTempDirectory("dbms-opt-idx-");
        Path heapFile = dir.resolve("heap.db");

        PersistentCatalogManager cat = new PersistentCatalogManager(dir);
        TableDefinition users = cat.createTable("users", List.of(
                new ColumnDefinition("id", ru.open.cu.student.memory.model.DataType.INT64, true),
                new ColumnDefinition("name", ru.open.cu.student.memory.model.DataType.VARCHAR, true)
        ));

        PageFileManager pfm = new HeapPageFileManager();
        PageAllocator allocator = new PageAllocator(heapFile, pfm);
        BufferPoolManager bpm = new DefaultBufferPoolManager(2, pfm, new LruReplacer(), heapFile);
        TableHeap heap = new TableHeap(bpm, allocator);
        RowSerializer ser = new RowSerializer();

        // Insert some rows so index build has data
        heap.insert(users, ser.serialize(new Row(List.of(1L, "Alice")), users));
        heap.insert(users, ser.serialize(new Row(List.of(2L, "Bob")), users));
        bpm.flushAllPages();
        cat.save();

        IndexManager im = new IndexManager(dir);
        im.createAndBuildIndex("idx_users_id", users, "id", IndexType.BTREE, heap, ser);

        // Build logical plan for SELECT with predicate on indexed column
        var tokens = new SqlLexer().tokenize("SELECT * FROM users WHERE id = 2;");
        var ast = new SqlParser(tokens).parse();
        QueryTree qt = new SemanticAnalyzer(cat).analyze(ast);
        LogicalPlan lp = new Planner().plan(qt);

        PhysicalPlan pp = new Optimizer(im).optimize(lp);
        Assertions.assertTrue(pp instanceof PSelectRoot);
        Assertions.assertTrue(containsIndexScan(((PSelectRoot) pp).root()), "Expected PIndexScan in physical plan");
    }

    @Test("keeps SeqScan when no index exists")
    public void testSeqScanWhenNoIndex() throws Exception {
        Path dir = Files.createTempDirectory("dbms-opt-seq-");
        PersistentCatalogManager cat = new PersistentCatalogManager(dir);
        cat.createTable("users", List.of(
                new ColumnDefinition("id", ru.open.cu.student.memory.model.DataType.INT64, true)
        ));

        IndexManager im = new IndexManager(dir);

        var tokens = new SqlLexer().tokenize("SELECT * FROM users WHERE id = 2;");
        var ast = new SqlParser(tokens).parse();
        QueryTree qt = new SemanticAnalyzer(cat).analyze(ast);
        LogicalPlan lp = new Planner().plan(qt);

        PhysicalPlan pp = new Optimizer(im).optimize(lp);
        Assertions.assertTrue(pp instanceof PSelectRoot);
        Assertions.assertFalse(containsIndexScan(((PSelectRoot) pp).root()), "Did not expect PIndexScan");
    }

    private static boolean containsIndexScan(PhysicalNode n) {
        if (n instanceof PIndexScan) return true;
        if (n instanceof PFilter f) return containsIndexScan(f.child());
        if (n instanceof PProject p) return containsIndexScan(p.child());
        return false;
    }
}
