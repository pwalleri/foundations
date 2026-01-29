package com.maildock.notifications;

import com.maildock.config.Env;
import com.maildock.domain.Parcel;
import com.maildock.metrics.MetricsService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class NotificationService {

    @PersistenceContext
    private EntityManager em;

    @Inject
    private MetricsService metrics;

    @Transactional
    public UUID enqueue(UUID parcelId, String subject, String body) {
        NotificationOutbox n = new NotificationOutbox();
        n.setId(UUID.randomUUID());
        n.setParcelId(parcelId);
        n.setChannel(Env.get("MAILDOCK_NOTIF_CHANNEL", "LOG"));
        n.setDestination(Env.get("MAILDOCK_NOTIF_DESTINATION", null));
        n.setSubject(subject);
        n.setBody(body);
        n.setStatus(NotificationStatus.QUEUED);
        n.setAttemptCount(0);
        n.setCreatedAt(OffsetDateTime.now());
        n.setNextAttemptAt(OffsetDateTime.now());

        em.persist(n);
        metrics.inc("notifications_queued_total");
        return n.getId();
    }

    @Transactional
    public UUID enqueueLog(String subject, String message) {
        return enqueue(null, subject, message);
    }

    @Transactional
    public UUID enqueueParcelReceived(Parcel parcel) {
        if (parcel == null) {
            return enqueueLog("Parcel received", "(null parcel)");
        }

        String subject = "Parcel received: " + parcel.getCarrier();
        String body =
                "Recipient: " + parcel.getRecipient()
                        + (parcel.getTrackingNumber() != null
                        ? " | Tracking: " + parcel.getTrackingNumber()
                        : "")
                        + " | ParcelId: " + parcel.getId();

        return enqueue(parcel.getId(), subject, body);
    }

    @Transactional
    public UUID enqueueParcelDelivered(Parcel parcel) {
        if (parcel == null) {
            return enqueueLog("Parcel delivered", "(null parcel)");
        }

        String subject = "Parcel delivered: " + parcel.getCarrier();
        String body =
                "Recipient: " + parcel.getRecipient()
                        + (parcel.getTrackingNumber() != null
                        ? " | Tracking: " + parcel.getTrackingNumber()
                        : "")
                        + " | ParcelId: " + parcel.getId();

        return enqueue(parcel.getId(), subject, body);
    }

    @Transactional
    public List<NotificationOutbox> listRecent(int limit) {
        return em.createQuery(
                        "select n from NotificationOutbox n order by n.createdAt desc",
                        NotificationOutbox.class)
                .setMaxResults(Math.max(1, Math.min(limit, 200)))
                .getResultList();
    }

    @Transactional
    public List<NotificationOutbox> listRecent(String status, int limit) {
        int lim = Math.max(1, Math.min(limit, 200));

        if (status == null || status.isBlank()) {
            return listRecent(lim);
        }

        NotificationStatus st;
        try {
            st = NotificationStatus.valueOf(status.trim().toUpperCase());
        } catch (Exception ignored) {
            return listRecent(lim);
        }

        return em.createQuery(
                        "select n from NotificationOutbox n where n.status = :st order by n.createdAt desc",
                        NotificationOutbox.class)
                .setParameter("st", st)
                .setMaxResults(lim)
                .getResultList();
    }

    @Transactional
    public int processDue(int limit) {
        int max = Math.max(1, Math.min(limit, 200));

        List<NotificationOutbox> due = em.createQuery(
                        "select n from NotificationOutbox n " +
                                "where n.status in (:queued,:failed) " +
                                "and n.nextAttemptAt <= :now " +
                                "order by n.nextAttemptAt asc",
                        NotificationOutbox.class)
                .setParameter("queued", NotificationStatus.QUEUED)
                .setParameter("failed", NotificationStatus.FAILED)
                .setParameter("now", OffsetDateTime.now())
                .setMaxResults(max)
                .getResultList();

        int processed = 0;
        for (NotificationOutbox n : due) {
            deliverOne(n);
            processed++;
        }
        return processed;
    }

    /**
     * Runs the outbox processor after setting the PostgreSQL search_path to the provided
     * tenant schema. This is primarily used by the EJB timer worker which does not
     * pass through HTTP filters.
     */
    @Transactional
    public int processDueInSchema(String schema, int limit) {
        if (schema == null || !schema.matches("t_[0-9a-f]{32}")) {
            return 0;
        }

        // search_path cannot be parameterized; validate strictly above.
        em.createNativeQuery("set search_path to " + schema).executeUpdate();
        return processDue(limit);
    }

    private void deliverOne(NotificationOutbox n) {
        int maxAttempts = Env.getInt("MAILDOCK_NOTIF_MAX_ATTEMPTS", 5);

        n.setStatus(NotificationStatus.SENDING);
        n.setAttemptCount(n.getAttemptCount() + 1);

        try {
            System.out.println(
                    "[MailDock][Notification] " + n.getSubject() + " :: " + n.getBody());

            n.setStatus(NotificationStatus.SENT);
            n.setSentAt(OffsetDateTime.now());
            n.setLastError(null);
            metrics.inc("notifications_sent_total");

        } catch (Exception e) {
            n.setLastError(String.valueOf(e.getMessage()));

            if (n.getAttemptCount() >= maxAttempts) {
                n.setStatus(NotificationStatus.FAILED);
                n.setNextAttemptAt(OffsetDateTime.now().plusHours(24));
            } else {
                n.setStatus(NotificationStatus.FAILED);
                n.setNextAttemptAt(nextAttempt(n.getAttemptCount()));
            }

            metrics.inc("notifications_failed_total");
        }
    }

    /** GUARANTEED monotonic backoff (test expects increase) */
    static OffsetDateTime nextAttempt(int attemptCount) {
        int[] seconds = new int[]{5, 15, 45, 120, 300, 600};
        int idx = Math.max(0, Math.min(attemptCount - 1, seconds.length - 1));
        return OffsetDateTime.now().plusSeconds(seconds[idx]);
    }
}
