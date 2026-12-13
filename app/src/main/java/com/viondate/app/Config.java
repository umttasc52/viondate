package com.viondate.app;

/**
 * Central application configuration.
 *
 * Replace placeholder values with the real backend URL and Agora App ID.
 * Never store passwords, API secrets, Agora App Certificate, or token-signing
 * credentials in the Android client.
 */
public final class Config {
    private Config() {}

    // Backend
    // Example format: https://api.your-domain.com/
    public static final String API_BASE_URL = "https://YOUR_API_DOMAIN/";

    // Network defaults
    public static final int CONNECT_TIMEOUT_SECONDS = 20;
    public static final int READ_TIMEOUT_SECONDS = 30;

    // Agora client configuration (App ID is safe to include in the client).
    public static final String AGORA_APP_ID = "YOUR_AGORA_APP_ID";
    public static final boolean AGORA_TOKEN_REQUIRED = true;

    // Backend API paths. Keep paths relative to API_BASE_URL.
    public static final String API_AUTH_LOGIN = "auth/login";
    public static final String API_AUTH_REGISTER = "auth/register";
    public static final String API_AUTH_REFRESH = "auth/refresh";
    public static final String API_PROFILE = "profile";
    public static final String API_PROFILE_PHOTOS = "profile/photos";
    public static final String API_DISCOVER = "discover";
    public static final String API_LIKES = "likes";
    public static final String API_MATCHES = "matches";
    public static final String API_CONVERSATIONS = "conversations";
    public static final String API_MESSAGES = "messages";
    public static final String API_AGORA_TOKEN = "calls/agora-token";

    // Intent extras shared by call-related screens.
    public static final String EXTRA_CALL_CHANNEL = "agora_channel";
    public static final String EXTRA_CALL_TOKEN = "agora_token";
    public static final String EXTRA_CALL_UID = "agora_uid";
    public static final String EXTRA_CALL_VIDEO_ENABLED = "agora_video_enabled";
}
