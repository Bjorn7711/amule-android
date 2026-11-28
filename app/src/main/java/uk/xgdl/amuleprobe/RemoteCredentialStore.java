package uk.xgdl.amuleprobe;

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

/** Keeps remote EC and optional guest API passwords encrypted with Android Keystore keys. */
final class RemoteCredentialStore {
    private static final String PREFS = "remote_connection_secret";
    private static final String CIPHER_TEXT = "cipher_text";
    private static final String IV = "iv";
    private static final String KEY_ALIAS = "amule_remote_ec_password";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String GUEST_PREFS = "guest_api_secret";
    private static final String GUEST_KEY_ALIAS = "amule_guest_api_password";

    private RemoteCredentialStore() { }

    static void save(Context context, String password) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getKey());
        byte[] encrypted = cipher.doFinal(password.getBytes(StandardCharsets.UTF_8));
        SharedPreferences.Editor edit = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(CIPHER_TEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(IV, Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP));
        if (!edit.commit()) throw new IllegalStateException("Could not save the remote EC password");
    }

    static String read(Context context) throws Exception {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String encryptedText = prefs.getString(CIPHER_TEXT, "");
        String ivText = prefs.getString(IV, "");
        if (encryptedText.isEmpty() || ivText.isEmpty()) return "";
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, getKey(), new GCMParameterSpec(128,
                Base64.decode(ivText, Base64.NO_WRAP)));
        return new String(cipher.doFinal(Base64.decode(encryptedText, Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }

    static void saveGuest(Context context, String password) throws Exception {
        save(context, password, GUEST_PREFS, GUEST_KEY_ALIAS);
    }

    static String readGuest(Context context) throws Exception {
        return read(context, GUEST_PREFS, GUEST_KEY_ALIAS);
    }

    private static void save(Context context, String password, String prefsName, String alias) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getKey(alias));
        byte[] encrypted = cipher.doFinal(password.getBytes(StandardCharsets.UTF_8));
        SharedPreferences.Editor edit = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
                .putString(CIPHER_TEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(IV, Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP));
        if (!edit.commit()) throw new IllegalStateException("Could not save the guest API password");
    }

    private static String read(Context context, String prefsName, String alias) throws Exception {
        SharedPreferences prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE);
        String encryptedText = prefs.getString(CIPHER_TEXT, "");
        String ivText = prefs.getString(IV, "");
        if (encryptedText.isEmpty() || ivText.isEmpty()) return "";
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, getKey(alias), new GCMParameterSpec(128,
                Base64.decode(ivText, Base64.NO_WRAP)));
        return new String(cipher.doFinal(Base64.decode(encryptedText, Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }

    private static SecretKey getKey() throws Exception {
        return getKey(KEY_ALIAS);
    }

    private static SecretKey getKey(String alias) throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);
        java.security.Key existing = keyStore.getKey(alias, null);
        if (existing instanceof SecretKey) return (SecretKey) existing;
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(alias,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generator.generateKey();
    }
}
