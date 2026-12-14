package com.viondate.app;

/** Central source of truth for Viondate Android client configuration. */
public final class Config {
    private Config() {}
    public static final String API_BASE_URL = "https://mobilprof.store/viondate/api/v1/";
    public static final String COUNTRIES_API_BASE_URL = "https://countriesnow.space/api/v0.1/";
    public static final int CONNECT_TIMEOUT_MS = 15_000;
    public static final int READ_TIMEOUT_MS = 20_000;
    public static final int UPLOAD_CONNECT_TIMEOUT_MS = 20_000;
    public static final int UPLOAD_READ_TIMEOUT_MS = 30_000;
    public static final String AGORA_APP_ID = "48a7e2a3bb4448cfacef692fe1033843";
    public static final boolean AGORA_TOKEN_REQUIRED = true;
    public static final String ACTION_HEALTH = "health";
    public static final String ACTION_AGORA_TOKEN = "agora-token";
    public static final String ACTION_MATCH_NEXT = "match-next";
    public static final String ACTION_MATCH_ACTION = "match-action";
    public static final String ACTION_LEGAL = "legal";
    public static final String ACTION_CHECK_EMAIL = "check-email";
    public static final String ACTION_CHECK_USERNAME = "check-username";
    public static final String ACTION_REGISTER = "register";
    public static final String ACTION_LOGIN = "login";
    public static final String ACTION_LOGOUT = "logout";
    public static final String ACTION_ME = "me";
    public static final String ACTION_UPDATE_PROFILE = "update-profile";
    public static final String ACTION_CHANGE_PASSWORD = "change-password";
    public static final String ACTION_DELETE_ACCOUNT = "delete-account";
    public static final String ACTION_REQUEST_PASSWORD_RESET = "request-password-reset";
    public static final String ACTION_RESET_PASSWORD = "reset-password";
    public static final String ACTION_RESEND_VERIFICATION = "resend-verification";
    public static final String ACTION_VERIFY_EMAIL = "verify-email";
    public static final String ACTION_HOBBIES = "hobbies";
    public static final String ACTION_PROFILE_LOCATION = "profile-location";
    public static final String ACTION_PROFILE_PHOTOS = "profile-photos";
    public static final String ACTION_PROFILE_PHOTO = "profile-photo";
    public static final String ACTION_UPLOAD_PROFILE_PHOTO = "upload-profile-photo";
    public static final String ACTION_DELETE_PROFILE_PHOTO = "delete-profile-photo";
    public static String apiAction(String action) {
        if (action == null || action.trim().isEmpty()) throw new IllegalArgumentException("API action cannot be empty");
        return API_BASE_URL + "?action=" + action;
    }
    public static final String EXTRA_CALL_MATCH_ID = "agora_match_id";
    public static final String EXTRA_CALL_APP_ID = "agora_app_id";
    public static final String EXTRA_CALL_CHANNEL = "agora_channel";
    public static final String EXTRA_CALL_TOKEN = "agora_token";
    public static final String EXTRA_CALL_UID = "agora_uid";
    public static final String EXTRA_CALL_VIDEO_ENABLED = "agora_video_enabled";
}
