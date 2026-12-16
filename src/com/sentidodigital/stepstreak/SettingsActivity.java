package com.sentidodigital.stepstreak;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

public class SettingsActivity extends Activity {

    private static final int REQ_NOTIF = 210;

    private EditText goalInput;
    private EditText strideInput;
    private Switch autoStartSwitch;
    private Switch reminderSwitch;
    private TextView reminderTime;
    private View reminderTimeRow;
    private TextView strideNote;

    private int reminderHour = Prefs.DEFAULT_REMINDER_HOUR;
    private int reminderMinute = Prefs.DEFAULT_REMINDER_MINUTE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        goalInput = (EditText) findViewById(R.id.goalInput);
        strideInput = (EditText) findViewById(R.id.strideInput);
        autoStartSwitch = (Switch) findViewById(R.id.autoStartSwitch);
        reminderSwitch = (Switch) findViewById(R.id.reminderSwitch);
        reminderTime = (TextView) findViewById(R.id.reminderTime);
        reminderTimeRow = findViewById(R.id.reminderTimeRow);
        strideNote = (TextView) findViewById(R.id.strideNote);

        goalInput.setText(String.valueOf(Prefs.goal(this)));
        strideInput.setText(String.valueOf(Prefs.strideCm(this)));
        autoStartSwitch.setChecked(Prefs.autoStart(this));

        reminderHour = Prefs.reminderHour(this);
        reminderMinute = Prefs.reminderMinute(this);
        reminderSwitch.setChecked(Prefs.reminderOn(this));
        showTime();

        reminderSwitch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dimTimeRow();
            }
        });

        View.OnClickListener pickTime = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickReminderTime();
            }
        };
        reminderTime.setOnClickListener(pickTime);
        reminderTimeRow.setOnClickListener(pickTime);

        strideInput.setTextColor(getColor(R.color.text));
        strideInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateStrideNote();
            }
        });
        updateStrideNote();

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btnSave).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!apply(true)) {
                    return;
                }
                if (reminderSwitch.isChecked() && !hasNotifications()) {
                    // El diálogo del sistema tiene que verse sobre esta pantalla,
                    // así que recién se cierra cuando el usuario responde.
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                            REQ_NOTIF);
                } else {
                    finish();
                }
            }
        });

        findViewById(R.id.btnDelete).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDelete();
            }
        });
    }

    private void dimTimeRow() {
        reminderTimeRow.setAlpha(reminderSwitch.isChecked() ? 1f : 0.45f);
    }

    private void showTime() {
        reminderTime.setText(formatTime(reminderHour, reminderMinute));
        dimTimeRow();
    }

    private void pickReminderTime() {
        new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            @Override
            public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                reminderHour = hourOfDay;
                reminderMinute = minute;
                showTime();
            }
        }, reminderHour, reminderMinute, true).show();
    }

    private static String formatTime(int hour, int minute) {
        return (hour < 10 ? "0" + hour : String.valueOf(hour))
                + ":"
                + (minute < 10 ? "0" + minute : String.valueOf(minute));
    }

    /**
     * Valida y guarda. Con loud=false no muestra errores: se usa al salir
     * para no dejar al usuario atrapado en la pantalla.
     */
    private boolean apply(boolean loud) {
        Integer goal = parseInt(goalInput.getText().toString());
        if (goal == null || goal < Prefs.MIN_GOAL || goal > Prefs.MAX_GOAL) {
            if (loud) {
                Toast.makeText(this, R.string.invalid_goal, Toast.LENGTH_LONG).show();
                goalInput.requestFocus();
            }
            return false;
        }

        Integer stride = parseInt(strideInput.getText().toString());
        if (stride == null || stride < Prefs.MIN_STRIDE || stride > Prefs.MAX_STRIDE) {
            if (loud) {
                Toast.makeText(this, R.string.invalid_stride, Toast.LENGTH_LONG).show();
                strideInput.requestFocus();
            }
            return false;
        }

        Prefs.setGoal(this, goal);
        Prefs.setStrideCm(this, stride);
        Prefs.setAutoStart(this, autoStartSwitch.isChecked());
        Prefs.setReminder(this, reminderSwitch.isChecked(), reminderHour, reminderMinute);
        Reminders.schedule(this);

        if (loud) {
            Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show();
        }
        return true;
    }

    private boolean hasNotifications() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_NOTIF) {
            return;
        }
        if (!hasNotifications()) {
            Toast.makeText(this, R.string.notif_blocked, Toast.LENGTH_LONG).show();
        }
        finish();
    }

    @Override
    public void onBackPressed() {
        apply(false);
        super.onBackPressed();
    }

    private void updateStrideNote() {
        Integer cm = parseInt(strideInput.getText().toString());
        if (cm == null || cm < Prefs.MIN_STRIDE || cm > Prefs.MAX_STRIDE) {
            strideNote.setVisibility(View.GONE);
            return;
        }
        float kmh = 100 * (cm / 100f) * 0.06f;
        strideNote.setVisibility(View.VISIBLE);
        strideNote.setText(getString(R.string.stride_note_fmt, cm,
                String.format(Dates.ES, "%.1f", kmh)));
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_confirm, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        wipe();
                    }
                })
                .show();
    }

    private void wipe() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                Store store = new Store(SettingsActivity.this);
                try {
                    store.clearAll();
                } catch (Throwable ignored) {
                    // si falla, igual se refresca la interfaz
                } finally {
                    store.close();
                }
                StepService.today = 0;
                StepWidget.update(SettingsActivity.this);

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(SettingsActivity.this, R.string.data_deleted,
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }).start();
    }

    private static Integer parseInt(String value) {
        if (value == null) {
            return null;
        }
        String clean = value.trim();
        if (clean.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(clean);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
