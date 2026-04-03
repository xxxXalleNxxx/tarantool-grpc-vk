package ru.arapov.wrapper;

import io.tarantool.driver.api.TarantoolClient;
import io.tarantool.driver.api.TarantoolClientFactory;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class TarantoolClientWrapper implements AutoCloseable {

    private static final String SPACE_NAME = "KV";
    private final TarantoolClient client;

    public TarantoolClientWrapper(String host, int port) {
        this.client = TarantoolClientFactory.createClient()
                .withAddress(host, port)
                .withConnectTimeout(10000)
                .build();
    }

    public CompletableFuture<Boolean> put(String key, byte[] value) {
        String lua;
        if (value == null) {
            lua = String.format("box.space.%s:replace({'%s', nil})", SPACE_NAME, key);
        } else {
            String valueStr = new String(value, StandardCharsets.UTF_8);
            lua = String.format("box.space.%s:replace({'%s', '%s'})", SPACE_NAME, key, valueStr);
        }
        return client.eval(lua)
                .thenApply(r -> true)
                .exceptionally(ex -> false);
    }

    public CompletableFuture<byte[]> get(String key) {
        String lua = String.format("return box.space.%s:get('%s')", SPACE_NAME, key);
        return client.eval(lua).thenApply(r -> {
            if (r == null) return null;
            if (r.isEmpty()) return null;
            List<?> inner = (List<?>) r.get(0);
            if (inner.size() > 1) {
                Object val = inner.get(1);
                if (val == null) return null;
                return val.toString().getBytes(StandardCharsets.UTF_8);
            }
            return null;
        });
    }

    public CompletableFuture<Boolean> delete(String key) {
        String lua = String.format("box.space.%s:delete('%s')", SPACE_NAME, key);
        return client.eval(lua).thenApply(r -> true).exceptionally(ex -> false);
    }

    public CompletableFuture<Long> count() {
        String lua = String.format("return box.space.%s:len()", SPACE_NAME);
        return client.eval(lua)
                .thenApply(r -> {
                    if (r == null) return 0L;
                    if (r instanceof Number) return ((Number) r).longValue();
                    if (!r.isEmpty() && r.get(0) instanceof Number) {
                        return ((Number) r.get(0)).longValue();
                    }
                    return 0L;
                });
    }

    public List<KeyValueEntry> range(String keySince, String keyTo) {
        String lua = String.format(
                "local r={} for _,t in pairs(box.space.%s:select({}, {iterator='GE'})) do if t[1]>='%s' and t[1]<='%s' then table.insert(r, t) end end return r",
                SPACE_NAME, keySince, keyTo);
        List<?> raw = client.eval(lua).join();
        List<KeyValueEntry> entries = new ArrayList<>();
        for (Object item : raw) {
            if (item instanceof List<?> tuple) {
                if (!tuple.isEmpty()) {
                    String key = tuple.get(0).toString();
                    byte[] value = null;
                    if (tuple.size() > 1 && tuple.get(1) != null && !tuple.get(1).toString().isEmpty()) {
                        value = tuple.get(1).toString().getBytes(StandardCharsets.UTF_8);
                    }
                    entries.add(new KeyValueEntry(key, value));
                }
            }
        }
        return entries;
    }

    public CompletableFuture<List<?>> eval(String lua) {
        return client.eval(lua);
    }

    public record KeyValueEntry(String key, byte[] value) {}

    @Override
    public void close() throws Exception {
        if (client != null) client.close();
    }
}