package io.github.javamastery.flagship.web;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.JedisPooled;
import redis.clients.jedis.StreamEntryID;
import redis.clients.jedis.exceptions.JedisDataException;
import redis.clients.jedis.params.XReadGroupParams;
import redis.clients.jedis.resps.StreamEntry;

record StatsStream(JedisPooled redis, String key) {
    private static final String GROUP = "statistics";
    private static final StreamEntryID START = new StreamEntryID("0-0");

    void run(ProgressStats stats) {
        ensureGroup();
        var entries = read(START);
        if (entries.isEmpty()) entries = read(StreamEntryID.UNRECEIVED_ENTRY);
        // Drain earlier deliveries before publishing another bounded batch.
        if (entries.isEmpty()) {
            for (var delivery : stats.pending()) {
                redis.xadd(key, StreamEntryID.NEW_ENTRY, Map.of(
                        "revision", delivery.revision().toString(), "attempts", Integer.toString(delivery.attempts())));
            }
            entries = read(StreamEntryID.UNRECEIVED_ENTRY);
        }
        for (var entry : entries) {
            var fields = entry.getFields();
            ProgressStats.Delivery delivery = null;
            try {
                delivery = new ProgressStats.Delivery(UUID.fromString(fields.getOrDefault("revision", "")),
                        Integer.parseInt(fields.get("attempts")));
            } catch (IllegalArgumentException invalid) {
                LoggerFactory.getLogger(StatsStream.class).warn("Invalid statistics message {}", entry.getID());
            }
            if (delivery != null) stats.consume(delivery);
            if (redis.xack(key, GROUP, entry.getID()) == 1) redis.xdel(key, entry.getID());
        }
    }

    private void ensureGroup() {
        try {
            redis.xgroupCreate(key, GROUP, START, true);
        } catch (JedisDataException error) {
            if (error.getMessage() == null || !error.getMessage().startsWith("BUSYGROUP ")) throw error;
        }
    }

    private List<StreamEntry> read(StreamEntryID offset) {
        var result = redis.xreadGroup(GROUP, "local", XReadGroupParams.xReadGroupParams().count(50),
                Map.of(key, offset));
        return result == null ? List.of() : result.stream().flatMap(batch -> batch.getValue().stream()).toList();
    }
}
