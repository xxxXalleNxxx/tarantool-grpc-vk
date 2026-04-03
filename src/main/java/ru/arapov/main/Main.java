package ru.arapov.main;

import ru.arapov.wrapper.TarantoolClientWrapper;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) {
        try (TarantoolClientWrapper client = new TarantoolClientWrapper("localhost", 3301)) {

            client.eval("box.space.KV:truncate()").join();

            System.out.println("\nPUT test");
            boolean success = client.put("user:1", "Alice".getBytes(StandardCharsets.UTF_8)).join();
            System.out.println("  Put user:1='Alice' -> " + success);

            success = client.put("user:2", null).join();
            System.out.println("  Put user:2=null -> " + success);

            success = client.put("user:1", "Bob".getBytes(StandardCharsets.UTF_8)).join();
            System.out.println("  Put user:1='Bob' (overwrite) -> " + success);

            System.out.println("\nGET test");
            byte[] val = client.get("user:1").join();
            System.out.println("  Get user:1 -> " + (val == null ? "null" : new String(val)));

            val = client.get("user:2").join();
            System.out.println("  Get user:2 -> " + (val == null ? "null" : new String(val)));

            val = client.get("user:999").join();
            System.out.println("  Get user:69 (not exists) -> " + (val == null ? "null" : new String(val)));

            System.out.println("\nCOUNT test");
            long count = client.count().join();
            System.out.println("  Total records: " + count);

            System.out.println("\nRANGE test");
            var entries = client.range("a", "z");
            for (var entry : entries) {
                String value = entry.value() != null ? new String(entry.value()) : "null";
                System.out.println("  " + entry.key() + " -> " + value);
            }

            System.out.println("\nDELETE test");
            success = client.delete("user:2").join();
            System.out.println("  Delete user:2 -> " + success);

            val = client.get("user:2").join();
            System.out.println("  Get user:2 after delete -> " + (val != null ? new String(val) : "null"));

            count = client.count().join();
            System.out.println("  Total records after delete: " + count);

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
}