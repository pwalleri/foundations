package com.maildock.analytics;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only analytics queries.
 *
 * IMPORTANT: This class must never mutate state. It is safe to enable for v1.5
 * without impacting v1.4 flows.
 */
@ApplicationScoped
public class AnalyticsService {

    @PersistenceContext
    private EntityManager em;

    /**
     * Returns dwell time statistics for parcels that have been picked up.
     *
     * @param days lookback window (1..365)
     */
    public Map<String, Object> dwell(int days) {
        int safeDays = clamp(days, 1, 365);

        // avg hours between received_at and picked_up_at for picked up parcels.
        // Using a parameterized interval pattern that works in PostgreSQL.
        Object[] row = (Object[]) em.createNativeQuery(
                        "select " +
                                "  count(*) as picked_up_count, " +
                                "  avg(extract(epoch from (picked_up_at - received_at))/3600.0) as avg_hours, " +
                                "  percentile_cont(0.5) within group (order by extract(epoch from (picked_up_at - received_at))/3600.0) as p50_hours " +
                                "from parcels " +
                                "where picked_up_at is not null " +
                                "  and received_at >= now() - (?1 * interval '1 day')")
                .setParameter(1, safeDays)
                .getSingleResult();

        long count = row[0] == null ? 0L : ((Number) row[0]).longValue();
        Double avg = toDouble(row[1]);
        Double p50 = toDouble(row[2]);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("days", safeDays);
        out.put("pickedUpCount", count);
        out.put("avgHours", avg);
        out.put("p50Hours", p50);
        return out;
    }

    /**
     * Volume by day+carrier.
     *
     * @param days lookback window (1..365)
     */
    public List<Map<String, Object>> volume(int days) {
        int safeDays = clamp(days, 1, 365);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery(
                        "select date_trunc('day', received_at) as day, carrier, count(*) as cnt " +
                                "from parcels " +
                                "where received_at >= now() - (?1 * interval '1 day') " +
                                "group by 1,2 " +
                                "order by 1 desc, 2 asc")
                .setParameter(1, safeDays)
                .getResultList();

        List<Map<String, Object>> out = new ArrayList<>();
        for (Object[] r : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("day", toIsoOffset(r[0]));
            item.put("carrier", r[1] == null ? "" : r[1].toString());
            item.put("count", r[2] == null ? 0L : ((Number) r[2]).longValue());
            out.add(item);
        }
        return out;
    }

    /**
     * Returns oldest not-picked-up parcels.
     *
     * @param minHours minimum age threshold (1..720)
     * @param limit    max rows (1..200)
     */
    public List<Map<String, Object>> bottlenecks(int minHours, int limit) {
        int safeMin = clamp(minHours, 1, 720);
        int safeLimit = clamp(limit, 1, 200);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery(
                        "select id, carrier, recipient, status, received_at, " +
                                "  extract(epoch from (now() - received_at))/3600.0 as age_hours " +
                                "from parcels " +
                                "where status <> 'PICKED_UP' " +
                                "  and received_at <= now() - (?1 * interval '1 hour') " +
                                "order by received_at asc " +
                                "limit ?2")
                .setParameter(1, safeMin)
                .setParameter(2, safeLimit)
                .getResultList();

        List<Map<String, Object>> out = new ArrayList<>();
        for (Object[] r : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", r[0] == null ? null : r[0].toString());
            item.put("carrier", r[1] == null ? "" : r[1].toString());
            item.put("recipient", r[2] == null ? "" : r[2].toString());
            item.put("status", r[3] == null ? "" : r[3].toString());
            item.put("receivedAt", toIsoOffset(r[4]));
            item.put("ageHours", toDouble(r[5]));
            out.add(item);
        }
        return out;
    }

    private static int clamp(int v, int min, int max) {
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }

    private static Double toDouble(Object o) {
        if (o == null) return null;
        if (o instanceof Double d) return d;
        if (o instanceof Float f) return (double) f;
        if (o instanceof BigDecimal bd) return bd.doubleValue();
        if (o instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(o.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private static String toIsoOffset(Object ts) {
        if (ts == null) return null;
        if (ts instanceof OffsetDateTime odt) return odt.toString();
        if (ts instanceof Timestamp t) {
            return t.toInstant().atOffset(ZoneOffset.UTC).toString();
        }
        // best effort
        return ts.toString();
    }
}
