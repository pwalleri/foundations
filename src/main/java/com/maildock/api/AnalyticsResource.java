package com.maildock.api;

import com.maildock.analytics.AnalyticsService;
import com.maildock.security.Roles;

import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.List;
import java.util.Map;

@Path("/analytics")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class AnalyticsResource {

    @Inject
    private AnalyticsService analytics;

    /**
     * Dwell time stats for picked-up parcels.
     *
     * @param days lookback window (default 30)
     */
    @GET
    @Path("/dwell")
    @RolesAllowed({ Roles.ORG_ADMIN, Roles.MANAGER, Roles.AUDITOR })
    public Map<String, Object> dwell(@QueryParam("days") Integer days) {
        return analytics.dwell(days == null ? 30 : days);
    }

    /**
     * Volume by day + carrier.
     *
     * @param days lookback window (default 30)
     */
    @GET
    @Path("/volume")
    @RolesAllowed({ Roles.ORG_ADMIN, Roles.MANAGER, Roles.AUDITOR })
    public List<Map<String, Object>> volume(@QueryParam("days") Integer days) {
        return analytics.volume(days == null ? 30 : days);
    }

    /**
     * Oldest not-picked-up parcels.
     *
     * @param minHours minimum age threshold in hours (default 24)
     * @param limit max rows (default 25)
     */
    @GET
    @Path("/bottlenecks")
    @RolesAllowed({ Roles.ORG_ADMIN, Roles.MANAGER, Roles.AUDITOR })
    public List<Map<String, Object>> bottlenecks(@QueryParam("minHours") Integer minHours,
                                                 @QueryParam("limit") Integer limit) {
        return analytics.bottlenecks(minHours == null ? 24 : minHours,
                limit == null ? 25 : limit);
    }
}
