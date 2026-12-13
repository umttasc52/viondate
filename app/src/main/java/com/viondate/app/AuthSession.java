package com.viondate.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class AuthSession {
    private static final String LEGACY_PREFS = "viondate_auth";
    private static final String SECURE_PREFS = "viondate_secure_auth";
    private static final String TOKEN = "access_token";
    private static final String CIPHER_TEXT = "token_ciphertext";
    private static final String IV = "token_iv";
    private static final String KEY_ALIAS = "viondate_auth_aes_gcm";
    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";
    private AuthSession() {}

    public static synchronized boolean save(Context context, String token) {
        if (token == null || !token.matches("[a-fA-F0-9]{64}")) return false;
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
            byte[] encrypted = cipher.doFinal(token.getBytes(StandardCharsets.UTF_8));
            SharedPreferences secure = securePrefs(context);
            boolean stored = secure.edit()
                    .putString(CIPHER_TEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                    .putString(IV, Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
                    .commit();
            if (stored) legacyPrefs(context).edit().remove(TOKEN).commit();
            return stored;
        } catch (Exception e) {
            return false;
        }
    }

    public static synchronized String token(Context context) {
        SharedPreferences secure = securePrefs(context);
        String encrypted = secure.getString(CIPHER_TEXT, null);
        String iv = secure.getString(IV, null);
        if (encrypted != null && iv != null) {
            try {
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(),
                        new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)));
                String value = new String(
                        cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP)),
                        StandardCharsets.UTF_8);
                if (value.matches("[a-fA-F0-9]{64}")) return value;
            } catch (Exception ignored) {
                // A missing/invalidated Keystore key requires the user to sign in again.
            }
            secure.edit().remove(CIPHER_TEXT).remove(IV).commit();
            return null;
        }

        // One-time migration from the previous private, but unencrypted, preference.
        String legacy = legacyPrefs(context).getString(TOKEN, null);
        if (legacy != null && legacy.matches("[a-fA-F0-9]{64}")) {
            if (save(context, legacy)) return legacy;
            return null;
        }
        return null;
    }

    public static boolean hasToken(Context context) {
        String value = token(context);
        return value != null && !value.isEmpty();
    }

    public static synchronized void clear(Context context) {
        securePrefs(context).edit().remove(CIPHER_TEXT).remove(IV).commit();
        legacyPrefs(context).edit().remove(TOKEN).commit();
    }

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
        keyStore.load(null);
        java.security.Key existing = keyStore.getKey(KEY_ALIAS, null);
        if (existing instanceof SecretKey) return (SecretKey) existing;

        KeyGenerator generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE);
        generator.init(new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generator.generateKey();
    }

    private static SharedPreferences securePrefs(Context context) {
        return context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE);
    }

    private static SharedPreferences legacyPrefs(Context context) {
        return context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE);
    }
}
