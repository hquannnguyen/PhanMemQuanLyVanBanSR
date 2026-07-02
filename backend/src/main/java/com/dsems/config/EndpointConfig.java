package com.dsems.config;

public final class EndpointConfig {

    private EndpointConfig() {
        // Prevent instantiation
    }

    public static final String API_PREFIX = "/api/v1";

    // Authentication Endpoints
    public static final String AUTH_BASE = API_PREFIX + "/auth";
    public static final String AUTH_LOGIN = AUTH_BASE + "/login";
    public static final String AUTH_LOGOUT = AUTH_BASE + "/logout";
    public static final String AUTH_REFRESH = AUTH_BASE + "/refresh";

    // Document Endpoints
    public static final String DOCUMENTS_BASE = API_PREFIX + "/documents";
    public static final String DOCUMENTS_EXPORT = DOCUMENTS_BASE + "/export";
    public static final String DOCUMENTS_CHECK_CODE = DOCUMENTS_BASE + "/check-code";
    public static final String DOCUMENTS_ID = DOCUMENTS_BASE + "/{id}";
    public static final String DOCUMENTS_ID_FILES = DOCUMENTS_BASE + "/{id}/files";
    
    // File view & download patterns
    public static final String DOCUMENTS_FILES_DOWNLOAD = DOCUMENTS_BASE + "/files/{storedName}/download";
    public static final String DOCUMENTS_FILES_VIEW = DOCUMENTS_BASE + "/files/{storedName}/view";
    
    public static final String DOCUMENTS_FILES_DOWNLOAD_PATTERN = DOCUMENTS_BASE + "/files/*/download";
    public static final String DOCUMENTS_FILES_VIEW_PATTERN = DOCUMENTS_BASE + "/files/*/view";

    // Category Endpoints
    public static final String CATEGORIES_BASE = API_PREFIX + "/categories";
    public static final String CATEGORIES_TREE = CATEGORIES_BASE + "/tree";

    // User Endpoints
    public static final String USERS_BASE = API_PREFIX + "/users";
    public static final String USERS_ACTIVE = USERS_BASE + "/active";

    // Notification Endpoints
    public static final String NOTIFICATIONS_BASE = API_PREFIX + "/notifications";
    
    // Audit Log Endpoints
    public static final String AUDIT_LOGS_BASE = API_PREFIX + "/audit-logs";
    
    // Alert Configuration Endpoints
    public static final String ALERT_CONFIGS_BASE = API_PREFIX + "/alert-configs";

    // Evaluation Endpoints
    public static final String EVALUATIONS_BASE = API_PREFIX + "/evaluations";

    // Dashboard Endpoints
    public static final String DASHBOARD_BASE = API_PREFIX + "/dashboard";
}
