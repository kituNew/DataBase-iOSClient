package ru.open.cu.student.tests.stages;

import ru.open.cu.student.catalog.manager.impl.PersistentCatalogManager;
import ru.open.cu.student.catalog.model.ColumnDefinition;
import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.index.IndexManager;
import ru.open.cu.student.memory.buffer.BufferPoolManager;
import ru.open.cu.student.memory.buffer.DefaultBufferPoolManager;
import ru.open.cu.student.memory.manager.HeapPageFileManager;
import ru.open.cu.student.memory.manager.PageFileManager;
import ru.open.cu.student.memory.replacer.impl.LruReplacer;
import ru.open.cu.student.sql.exec.*;
import ru.open.cu.student.sql.plan.physical.*;
import ru.open.cu.student.storage.*;
import ru.open.cu.student.tests.framework.Assertions;
import ru.open.cu.student.tests.framework.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ExecutorFactoryStageTest {

    @Test("creates executors matching physical plan nodes")
    public void testFactoryCreatesCorrectExecutorTypes() throws Exception {
        Path dir = Files.createTempDirectory("dbms-execfac-");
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
        IndexManager im = new IndexManager(dir);

        ExecutionContext ctx = new ExecutionContext(dir, cat, bpm, allocator, heap, ser, im);
        ExecutorFactory f = new ExecutorFactory(ctx);

        // Project(Filter(SeqScan))
        PhysicalNode node = new PProject(List.of(0, 1),
                new PFilter(new ru.open.cu.student.sql.semantic.PredCompare(0, ru.open.cu.student.index.CompareOp.EQ, 1L),
                        new PSeqScan(users)));
        PhysicalPlan plan = new PSelectRoot(node);

        Executor exec = f.create(plan);
        Assertions.assertEquals("ProjectExecutor", exec.getClass().getSimpleName());

        // Simple SeqScan
        Executor exec2 = f.create(new PSelectRoot(new PSeqScan(users)));
        Assertions.assertEquals("SeqScanExecutor", exec2.getClass().getSimpleName());

        // CreateTable/Insert/CreateIndex are separate physical plans
        Executor exec3 = f.create(new PCreateTable("t", List.of(new ColumnDefinition("id", ru.open.cu.student.memory.model.DataType.INT64, true))));
        Assertions.assertEquals("CreateTableExecutor", exec3.getClass().getSimpleName());
    }
}
