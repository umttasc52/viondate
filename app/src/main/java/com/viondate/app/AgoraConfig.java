package com.viondate.app;

/**
 * Central Agora configuration.
 * App ID is public client configuration. Never put App Certificate or server secrets here.
 */
public final class AgoraConfig {
    private AgoraConfig() {}

    // Replace this placeholder with the App ID from Agora Console.
    public static final String APP_ID = "YOUR_AGORA_APP_ID";

    // Production calls should receive a short-lived RTC token from the backend.
    public static final boolean TOKEN_REQUIRED = false;

    public static final String EXTRA_CHANNEL = "agora_channel";
    public static final String EXTRA_TOKEN = "agora_token";
    public static final String EXTRA_UID = "agora_uid";
    public static final String EXTRA_VIDEO_ENABLED = "agora_video_enabled";
}
