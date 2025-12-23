package ru.open.cu.student.tests.stages;

import ru.open.cu.student.catalog.manager.impl.PersistentCatalogManager;
import ru.open.cu.student.catalog.model.ColumnDefinition;
import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.memory.buffer.BufferPoolManager;
import ru.open.cu.student.memory.buffer.DefaultBufferPoolManager;
import ru.open.cu.student.memory.manager.HeapPageFileManager;
import ru.open.cu.student.memory.manager.PageFileManager;
import ru.open.cu.student.memory.page.HeapPage;
import ru.open.cu.student.memory.replacer.impl.LruReplacer;
import ru.open.cu.student.storage.*;
import ru.open.cu.student.tests.framework.Assertions;
import ru.open.cu.student.tests.framework.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class StorageStageTest {

    @Test("HeapPage writes and reads slotted records")
    public void testHeapPageReadWrite() {
        HeapPage p = new HeapPage(0);
        byte[] a = "hello".getBytes(StandardCharsets.UTF_8);
        byte[] b = "world".getBytes(StandardCharsets.UTF_8);

        p.write(a);
        p.write(b);

        Assertions.assertEquals(2, p.size());
        Assertions.assertEquals("hello", new String(p.read(0), StandardCharsets.UTF_8));
        Assertions.assertEquals("world", new String(p.read(1), StandardCharsets.UTF_8));
    }

    @Test("TableHeap insert/scan/fetch works")
    public void testTableHeapInsertScanFetch() throws Exception {
        Path dir = Files.createTempDirectory("dbms-storage-");
        Path heapFile = dir.resolve("heap.db");

        PersistentCatalogManager cat = new PersistentCatalogManager(dir);
        TableDefinition t = cat.createTable("users", List.of(
                new ColumnDefinition("id", ru.open.cu.student.memory.model.DataType.INT64, true),
                new ColumnDefinition("name", ru.open.cu.student.memory.model.DataType.VARCHAR, true)
        ));

        PageFileManager pfm = new HeapPageFileManager();
        PageAllocator allocator = new PageAllocator(heapFile, pfm);
        BufferPoolManager bpm = new DefaultBufferPoolManager(2, pfm, new LruReplacer(), heapFile);
        TableHeap heap = new TableHeap(bpm, allocator);
        RowSerializer ser = new RowSerializer();

        TID tid1 = heap.insert(t, ser.serialize(new Row(List.of(1L, "Alice")), t));
        TID tid2 = heap.insert(t, ser.serialize(new Row(List.of(2L, "Bob")), t));

        // fetch by TID
        Row r1 = ser.deserialize(heap.fetch(t, tid1), t);
        Row r2 = ser.deserialize(heap.fetch(t, tid2), t);
        Assertions.assertEquals(1L, r1.get(0));
        Assertions.assertEquals("Alice", r1.get(1));
        Assertions.assertEquals(2L, r2.get(0));
        Assertions.assertEquals("Bob", r2.get(1));

        // scan sees both
        int count = 0;
        for (TupleRecord tr : heap.scan(t)) {
            Row rr = ser.deserialize(tr.bytes(), t);
            Assertions.assertNotNull(rr);
            count++;
        }
        Assertions.assertEquals(2, count);
    }
}
