package ru.open.cu.student.storage;

import ru.open.cu.student.catalog.model.ColumnDefinition;
import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.memory.model.DataType;
import ru.open.cu.student.memory.model.HeapTuple;
import ru.open.cu.student.memory.serializer.HeapTupleSerializer;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Row -> bytes encoding for HeapPage.
 * For each column (schema order):
 *   int32 len (-1 for NULL), then len bytes in HeapTupleSerializer format.
 */
public class RowSerializer {

    private final HeapTupleSerializer tupleSerializer = new HeapTupleSerializer();

    public byte[] serialize(Row row, TableDefinition schema) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(baos);

            List<ColumnDefinition> cols = schema.getColumns();
            if (row.values().size() != cols.size()) {
                throw new IllegalArgumentException("Expected " + cols.size() + " values, got " + row.values().size());
            }

            for (int i = 0; i < cols.size(); i++) {
                Object v = row.get(i);
                if (v == null) {
                    out.writeInt(-1);
                    continue;
                }
                DataType type = cols.get(i).getType();
                HeapTuple tuple = tupleSerializer.serialize(coerce(v, type), type);
                out.writeInt(tuple.data().length);
                out.write(tuple.data());
            }

            out.flush();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public Row deserialize(byte[] bytes, TableDefinition schema) {
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
            List<Object> values = new ArrayList<>();
            for (ColumnDefinition c : schema.getColumns()) {
                int len = in.readInt();
                if (len < 0) {
                    values.add(null);
                    continue;
                }
                byte[] data = in.readNBytes(len);
                HeapTuple tuple = new HeapTuple(data, c.getType());
                Object v = tupleSerializer.deserialize(tuple);
                values.add(v);
            }
            return new Row(values);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static Object coerce(Object v, DataType type) {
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
