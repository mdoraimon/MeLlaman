package com.mellaman.app;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    private static final String FILE = "me_llaman";
    private static final String KEY_CONTACT = "contact";
    private static final String KEY_TRIGGER_AT = "trigger_at";

    private Prefs() {
    }

    static String getContact(Context context) {
        return preferences(context).getString(KEY_CONTACT, "Trabajo");
    }

    static void setContact(Context context, String contact) {
        preferences(context).edit().putString(KEY_CONTACT, contact).apply();
    }

    static long getTriggerAt(Context context) {
        return preferences(context).getLong(KEY_TRIGGER_AT, 0L);
    }

    static void setTriggerAt(Context context, long triggerAt) {
        preferences(context).edit().putLong(KEY_TRIGGER_AT, triggerAt).apply();
    }

    static void clearTrigger(Context context) {
        preferences(context).edit().remove(KEY_TRIGGER_AT).apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}
