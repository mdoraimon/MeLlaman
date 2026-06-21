package com.mellaman.app;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

public class ActiveCallActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long startedAt;
    private TextView duration;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            long seconds = (System.currentTimeMillis() - startedAt) / 1_000L;
            duration.setText(String.format("%02d:%02d", seconds / 60, seconds % 60));
            handler.postDelayed(this, 1_000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        RingingService.stop(this);
        getWindow().setStatusBarColor(getColor(R.color.navy));
        getWindow().setNavigationBarColor(getColor(R.color.navy));

        String contact = getIntent().getStringExtra(RingingService.EXTRA_CONTACT);
        if (contact == null || contact.trim().isEmpty()) {
            contact = Prefs.getContact(this);
        }
        setContentView(buildContent(contact));
        startedAt = System.currentTimeMillis();
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(ticker);
        super.onPause();
    }

    private LinearLayout buildContent(String contact) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(28), dp(60), dp(28), dp(42));
        root.setBackgroundColor(getColor(R.color.navy));

        TextView status = text("LLAMADA EN CURSO", 14, getColor(R.color.green));
        status.setLetterSpacing(0.12f);
        root.addView(status);

        TextView avatar = text(initialFor(contact), 62, Color.WHITE);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackgroundResource(R.drawable.circle_avatar);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(132), dp(132));
        avatarParams.setMargins(0, dp(48), 0, dp(24));
        root.addView(avatar, avatarParams);

        TextView name = text(contact, 34, Color.WHITE);
        name.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(name);

        duration = text("00:00", 19, getColor(R.color.muted));
        duration.setPadding(0, dp(10), 0, 0);
        root.addView(duration);

        Space spacer = new Space(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1f));

        Button endButton = new Button(this);
        endButton.setText("✕");
        endButton.setTextColor(Color.WHITE);
        endButton.setTextSize(30);
        endButton.setBackgroundResource(R.drawable.circle_red);
        endButton.setOnClickListener(v -> finish());
        root.addView(endButton, new LinearLayout.LayoutParams(dp(78), dp(78)));

        TextView endLabel = text("Colgar", 15, Color.WHITE);
        endLabel.setPadding(0, dp(10), 0, 0);
        root.addView(endLabel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        return root;
    }

    private TextView text(String value, float size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        return view;
    }

    private String initialFor(String value) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.isEmpty() ? "T" : trimmed.substring(0, 1).toUpperCase();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
