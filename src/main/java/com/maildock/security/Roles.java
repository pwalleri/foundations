package com.maildock.security;

/**
 * Central role definitions for MailDock.
 * These values must match JWT role claims exactly.
 */
public final class Roles {

    private Roles() {}

    // Organization-level
    public static final String ORG_ADMIN = "ORG_ADMIN";
    public static final String MANAGER   = "MANAGER";
    public static final String AUDITOR   = "AUDITOR";

    // MailDock-specific
    public static final String MAIL_CLERK = "MAIL_CLERK";

}
