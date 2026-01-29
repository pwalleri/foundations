package com.maildock.api;

import com.maildock.analytics.AnalyticsService;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnalyticsResourceTest {

    @Test
    void defaultsAreAppliedWhenQueryParamsMissing() throws Exception {
        AnalyticsService svc = mock(AnalyticsService.class);

        when(svc.dwell(30)).thenReturn(Map.of("days", 30));
        when(svc.volume(30)).thenReturn(List.of(Map.of("day", "2026-01-01")));
        when(svc.bottlenecks(24, 25)).thenReturn(List.of());

        AnalyticsResource r = new AnalyticsResource();
        inject(r, "analytics", svc);

        assertEquals(30, r.dwell(null).get("days"));
        assertEquals(1, r.volume(null).size());
        assertNotNull(r.bottlenecks(null, null));

        verify(svc).dwell(30);
        verify(svc).volume(30);
        verify(svc).bottlenecks(24, 25);
    }

    @Test
    void paramsAreForwarded() throws Exception {
        AnalyticsService svc = mock(AnalyticsService.class);
        when(svc.dwell(7)).thenReturn(Map.of("days", 7));

        AnalyticsResource r = new AnalyticsResource();
        inject(r, "analytics", svc);

        assertEquals(7, r.dwell(7).get("days"));
        verify(svc).dwell(7);
    }

    private static void inject(Object target, String field, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
