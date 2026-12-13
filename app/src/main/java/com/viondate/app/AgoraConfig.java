package com.viondate.app;

/**
 * Backward-compatible Agora configuration aliases.
 * New application settings belong in Config.java.
 */
@Deprecated
public final class AgoraConfig {
    private AgoraConfig() {}

    public static final String APP_ID = Config.AGORA_APP_ID;
    public static final boolean TOKEN_REQUIRED = Config.AGORA_TOKEN_REQUIRED;

    public static final String EXTRA_CHANNEL = Config.EXTRA_CALL_CHANNEL;
    public static final String EXTRA_TOKEN = Config.EXTRA_CALL_TOKEN;
    public static final String EXTRA_UID = Config.EXTRA_CALL_UID;
    public static final String EXTRA_VIDEO_ENABLED = Config.EXTRA_CALL_VIDEO_ENABLED;
}
