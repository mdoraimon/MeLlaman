package com.mellaman.app;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.Date;

public class MainActivity extends Activity {
    private static final int REQUEST_NOTIFICATIONS = 100;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final int[] quickMinutes = {1, 2, 5, 10};

    private EditText minutesInput;
    private EditText contactInput;
    private TextView statusText;
    private Button cancelButton;
    private Button fullScreenButton;
    private Button[] quickButtons;
    private boolean pendingSchedule;
    private boolean waitingForExactAlarmPermission;

    private final Runnable statusUpdater = new Runnable() {
        @Override
        public void run() {
            renderStatus();
            handler.postDelayed(this, 1_000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(getColor(R.color.navy));
        getWindow().setNavigationBarColor(getColor(R.color.navy));
        setContentView(buildContent());
        selectMinutes(2);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(statusUpdater);
        handler.post(statusUpdater);

        if (waitingForExactAlarmPermission) {
            waitingForExactAlarmPermission = false;
            if (CallScheduler.canScheduleExact(this)) {
                continuePendingSchedule();
            } else {
                pendingSchedule = false;
                Toast.makeText(
                        this,
                        "Activa «Alarmas y recordatorios» para programar la llamada con precisión.",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(statusUpdater);
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATIONS) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                continuePendingSchedule();
            } else {
                pendingSchedule = false;
                Toast.makeText(
                        this,
                        "Las notificaciones son necesarias para mostrar la llamada.",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    private View buildContent() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(getColor(R.color.navy));

        LinearLayout root = verticalLayout();
        root.setPadding(dp(24), dp(30), dp(24), dp(30));
        scroll.addView(root, matchWrap());

        TextView eyebrow = label("SALIDA DE EMERGENCIA", 12, getColor(R.color.green));
        eyebrow.setLetterSpacing(0.12f);
        root.addView(eyebrow);

        TextView title = label("¿Cuándo quieres\nque te llamen?", 34, Color.WHITE);
        title.setPadding(0, dp(8), 0, dp(8));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        TextView subtitle = label(
                "Programa una llamada simulada. Todo ocurre en tu móvil.",
                16,
                getColor(R.color.muted)
        );
        root.addView(subtitle);

        LinearLayout quickRow = new LinearLayout(this);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);
        quickRow.setGravity(Gravity.CENTER);
        quickRow.setPadding(0, dp(28), 0, dp(14));
        root.addView(quickRow, matchWrap());

        quickButtons = new Button[quickMinutes.length];
        for (int i = 0; i < quickMinutes.length; i++) {
            final int value = quickMinutes[i];
            Button button = secondaryButton(value + " min");
            button.setOnClickListener(v -> selectMinutes(value));
            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(0, dp(52), 1f);
            if (i > 0) {
                params.setMarginStart(dp(8));
            }
            quickRow.addView(button, params);
            quickButtons[i] = button;
        }

        LinearLayout customRow = new LinearLayout(this);
        customRow.setOrientation(LinearLayout.HORIZONTAL);
        customRow.setGravity(Gravity.CENTER_VERTICAL);
        customRow.setBackgroundResource(R.drawable.panel);
        customRow.setPadding(dp(18), dp(12), dp(18), dp(12));
        root.addView(customRow, matchWrap());

        TextView customLabel = label("Otros minutos", 16, Color.WHITE);
        customRow.addView(customLabel, new LinearLayout.LayoutParams(0, dp(48), 1f));

        minutesInput = new EditText(this);
        minutesInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        minutesInput.setTextColor(Color.WHITE);
        minutesInput.setTextSize(20);
        minutesInput.setGravity(Gravity.CENTER);
        minutesInput.setSelectAllOnFocus(true);
        minutesInput.setBackgroundResource(R.drawable.button_secondary);
        customRow.addView(minutesInput, new LinearLayout.LayoutParams(dp(76), dp(48)));
        minutesInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                try {
                    updateQuickSelection(Integer.parseInt(s.toString()));
                } catch (NumberFormatException ignored) {
                    updateQuickSelection(-1);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        TextView contactLabel = label("¿Quién llama?", 14, getColor(R.color.muted));
        contactLabel.setPadding(0, dp(26), 0, dp(8));
        root.addView(contactLabel);

        contactInput = new EditText(this);
        contactInput.setSingleLine(true);
        contactInput.setText(Prefs.getContact(this));
        contactInput.setHint("Trabajo");
        contactInput.setHintTextColor(getColor(R.color.muted));
        contactInput.setTextColor(Color.WHITE);
        contactInput.setTextSize(18);
        contactInput.setPadding(dp(18), 0, dp(18), 0);
        contactInput.setBackgroundResource(R.drawable.panel);
        root.addView(contactInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(58)
        ));

        Button scheduleButton = new Button(this);
        scheduleButton.setText("Programar llamada");
        scheduleButton.setTextColor(getColor(R.color.navy));
        scheduleButton.setTextSize(18);
        scheduleButton.setAllCaps(false);
        scheduleButton.setTypeface(null, android.graphics.Typeface.BOLD);
        scheduleButton.setBackgroundResource(R.drawable.button_primary);
        scheduleButton.setOnClickListener(v -> startScheduleFlow());
        LinearLayout.LayoutParams scheduleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(64)
        );
        scheduleParams.setMargins(0, dp(28), 0, dp(18));
        root.addView(scheduleButton, scheduleParams);

        LinearLayout statusPanel = verticalLayout();
        statusPanel.setGravity(Gravity.CENTER);
        statusPanel.setPadding(dp(18), dp(18), dp(18), dp(18));
        statusPanel.setBackgroundResource(R.drawable.panel);
        root.addView(statusPanel, matchWrap());

        statusText = label("No hay ninguna llamada programada", 15, Color.WHITE);
        statusText.setGravity(Gravity.CENTER);
        statusPanel.addView(statusText);

        cancelButton = secondaryButton("Cancelar llamada");
        cancelButton.setTextColor(getColor(R.color.red));
        cancelButton.setOnClickListener(v -> {
            CallScheduler.cancel(this);
            renderStatus();
            Toast.makeText(this, "Llamada cancelada", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(50)
        );
        cancelParams.setMargins(0, dp(14), 0, 0);
        statusPanel.addView(cancelButton, cancelParams);

        fullScreenButton = secondaryButton("Permitir pantalla completa");
        fullScreenButton.setOnClickListener(v -> openFullScreenSettings());
        LinearLayout.LayoutParams fullScreenParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(50)
        );
        fullScreenParams.setMargins(0, dp(12), 0, 0);
        root.addView(fullScreenButton, fullScreenParams);

        TextView privacy = label(
                "Sin Internet · Sin contactos · Sin recopilación de datos",
                12,
                getColor(R.color.muted)
        );
        privacy.setGravity(Gravity.CENTER);
        privacy.setPadding(0, dp(20), 0, 0);
        root.addView(privacy);

        return scroll;
    }

    private void startScheduleFlow() {
        pendingSchedule = true;

        String contact = contactInput.getText().toString().trim();
        if (contact.isEmpty()) {
            contact = "Trabajo";
            contactInput.setText(contact);
        }
        Prefs.setContact(this, contact);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_NOTIFICATIONS
            );
            return;
        }

        continuePendingSchedule();
    }

    private void continuePendingSchedule() {
        if (!pendingSchedule) {
            return;
        }

        if (!CallScheduler.canScheduleExact(this)) {
            waitingForExactAlarmPermission = true;
            Intent intent = new Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:" + getPackageName())
            );
            startActivity(intent);
            return;
        }

        int minutes = parsedMinutes();
        CallScheduler.schedule(this, minutes);
        pendingSchedule = false;
        renderStatus();
        Toast.makeText(
                this,
                "Llamada programada para dentro de " + minutes + " min",
                Toast.LENGTH_SHORT
        ).show();
    }

    private int parsedMinutes() {
        try {
            int minutes = Integer.parseInt(minutesInput.getText().toString());
            return Math.max(1, Math.min(minutes, 60));
        } catch (NumberFormatException ignored) {
            minutesInput.setText("2");
            return 2;
        }
    }

    private void selectMinutes(int minutes) {
        minutesInput.setText(String.valueOf(minutes));
        updateQuickSelection(minutes);
    }

    private void updateQuickSelection(int minutes) {
        if (quickButtons == null) {
            return;
        }
        for (int i = 0; i < quickButtons.length; i++) {
            boolean selected = quickMinutes[i] == minutes;
            quickButtons[i].setText((selected ? "✓ " : "") + quickMinutes[i] + " min");
            quickButtons[i].setTextColor(
                    selected ? getColor(R.color.green) : Color.WHITE
            );
        }
    }

    private void renderStatus() {
        long triggerAt = Prefs.getTriggerAt(this);
        boolean scheduled = triggerAt > System.currentTimeMillis();
        cancelButton.setVisibility(scheduled ? View.VISIBLE : View.GONE);

        if (scheduled) {
            long remainingSeconds = Math.max(
                    0,
                    (triggerAt - System.currentTimeMillis() + 999) / 1_000
            );
            long minutes = remainingSeconds / 60;
            long seconds = remainingSeconds % 60;
            String time = DateFormat.getTimeInstance(DateFormat.SHORT)
                    .format(new Date(triggerAt));
            statusText.setText(
                    "Llamada programada a las " + time
                            + "\nQuedan " + String.format("%02d:%02d", minutes, seconds)
            );
        } else {
            if (triggerAt != 0L) {
                Prefs.clearTrigger(this);
            }
            statusText.setText("No hay ninguna llamada programada");
        }

        fullScreenButton.setVisibility(canUseFullScreenIntent() ? View.GONE : View.VISIBLE);
    }

    private boolean canUseFullScreenIntent() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return true;
        }
        NotificationManager manager = getSystemService(NotificationManager.class);
        return manager != null && manager.canUseFullScreenIntent();
    }

    private void openFullScreenSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent intent = new Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:" + getPackageName())
            );
            startActivity(intent);
        }
    }

    private LinearLayout verticalLayout() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private TextView label(String text, float size, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setLineSpacing(0, 1.08f);
        return view;
    }

    private Button secondaryButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setBackgroundResource(R.drawable.button_secondary);
        return button;
    }

    private ViewGroup.LayoutParams matchWrap() {
        return new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
