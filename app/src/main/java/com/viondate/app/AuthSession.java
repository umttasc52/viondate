package com.viondate.app;

import android.content.Context;
import android.content.SharedPreferences;

public final class AuthSession {
    private static final String PREFS = "viondate_auth";
    private static final String TOKEN = "access_token";
    private AuthSession() {}
    public static void save(Context context, String token) { prefs(context).edit().putString(TOKEN, token).apply(); }
    public static String token(Context context) { return prefs(context).getString(TOKEN, null); }
    public static boolean hasToken(Context context) { String value=token(context); return value!=null&&!value.isEmpty(); }
    public static void clear(Context context) { prefs(context).edit().remove(TOKEN).apply(); }
    private static SharedPreferences prefs(Context context) { return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
}
