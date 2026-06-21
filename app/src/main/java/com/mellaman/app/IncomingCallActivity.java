package com.mellaman.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

public class IncomingCallActivity extends Activity {
    private String contact;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        );
        getWindow().setStatusBarColor(getColor(R.color.navy));
        getWindow().setNavigationBarColor(getColor(R.color.navy));

        contact = getIntent().getStringExtra(RingingService.EXTRA_CONTACT);
        if (contact == null || contact.trim().isEmpty()) {
            contact = Prefs.getContact(this);
        }
        setContentView(buildContent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override
    public void onBackPressed() {
        decline();
    }

    private LinearLayout buildContent() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(28), dp(54), dp(28), dp(40));
        root.setBackgroundColor(getColor(R.color.navy));

        TextView type = text("LLAMADA ENTRANTE", 14, getColor(R.color.muted));
        type.setLetterSpacing(0.12f);
        root.addView(type);

        TextView avatar = text(initialFor(contact), 62, Color.WHITE);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackgroundResource(R.drawable.circle_avatar);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(132), dp(132));
        avatarParams.setMargins(0, dp(48), 0, dp(24));
        root.addView(avatar, avatarParams);

        TextView name = text(contact, 34, Color.WHITE);
        name.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(name);

        TextView mobile = text("móvil", 17, getColor(R.color.muted));
        mobile.setPadding(0, dp(8), 0, 0);
        root.addView(mobile);

        Space spacer = new Space(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1f));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        root.addView(actions, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout declineColumn = actionColumn(
                "✕",
                getString(R.string.decline),
                R.drawable.circle_red,
                v -> decline()
        );
        actions.addView(declineColumn, new LinearLayout.LayoutParams(0, dp(124), 1f));

        LinearLayout answerColumn = actionColumn(
                "✓",
                getString(R.string.answer),
                R.drawable.circle_green,
                v -> answer()
        );
        actions.addView(answerColumn, new LinearLayout.LayoutParams(0, dp(124), 1f));

        return root;
    }

    private LinearLayout actionColumn(
            String symbol,
            String label,
            int background,
            android.view.View.OnClickListener listener
    ) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);

        Button button = new Button(this);
        button.setText(symbol);
        button.setTextColor(Color.WHITE);
        button.setTextSize(28);
        button.setBackgroundResource(background);
        button.setOnClickListener(listener);
        column.addView(button, new LinearLayout.LayoutParams(dp(74), dp(74)));

        TextView caption = text(label, 15, Color.WHITE);
        caption.setPadding(0, dp(8), 0, 0);
        column.addView(caption);
        return column;
    }

    private void answer() {
        RingingService.stop(this);
        startActivity(
                new Intent(this, ActiveCallActivity.class)
                        .putExtra(RingingService.EXTRA_CONTACT, contact)
        );
        finish();
    }

    private void decline() {
        RingingService.stop(this);
        finishAndRemoveTask();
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
