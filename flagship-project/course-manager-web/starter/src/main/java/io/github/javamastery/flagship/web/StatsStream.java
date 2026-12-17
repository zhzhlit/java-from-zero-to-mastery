package io.github.javamastery.flagship.web;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import redis.clients.jedis.JedisPooled;
import redis.clients.jedis.StreamEntryID;
import redis.clients.jedis.exceptions.JedisDataException;
import redis.clients.jedis.params.XReadGroupParams;
import redis.clients.jedis.resps.StreamEntry;

record StatsStream(JedisPooled redis, String key) {
    private static final String GROUP = "statistics";
    private static final StreamEntryID START = new StreamEntryID("0-0");

    void run(ProgressStats stats) {
        throw new UnsupportedOperationException("Drain pending messages, publish and acknowledge after processing");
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
