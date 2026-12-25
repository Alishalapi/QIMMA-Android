package com.qimma.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {
    private static final int GOLD = Color.rgb(201, 162, 39);
    private static final int BACKGROUND = Color.rgb(16, 18, 20);
    private static final int CARD = Color.rgb(31, 34, 37);
    private static final int TASK_COUNT = 10;
    private static final int EXPORT_REQUEST = 41;
    private static final int IMPORT_REQUEST = 42;
    private static final int NOTIFICATION_PERMISSION_REQUEST = 43;
    private static final int[][] TASKS = {
            {R.string.task_marketing_learn, R.string.task_marketing_action},
            {R.string.task_fitness_workout, R.string.task_fitness_nutrition},
            {R.string.task_courage_step, R.string.task_courage_face},
            {R.string.task_mind_read, R.string.task_mind_calm},
            {R.string.task_discipline_start, R.string.task_discipline_review}
    };
    private static final int[] CATEGORY_NAMES = {
            R.string.category_marketing,
            R.string.category_fitness,
            R.string.category_courage,
            R.string.category_mind,
            R.string.category_discipline
    };

    private SharedPreferences preferences;
    private LinearLayout page;
    private TextView dayLabel;
    private TextView pointsLabel;
    private TextView progressLabel;
    private TextView statsLabel;
    private ProgressBar todayProgress;
    private Switch reminderSwitch;
    private TextView reminderTimeLabel;
    private Calendar challengeStart;
    private Calendar today;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        preferences = getSharedPreferences("qimma_data", MODE_PRIVATE);
        today = startOfDay(Calendar.getInstance());
        long savedStart = preferences.getLong("start_date", 0L);
        if (savedStart == 0L) {
            savedStart = today.getTimeInMillis();
            preferences.edit().putLong("start_date", savedStart).apply();
        }
        challengeStart = startOfDay(calendarAt(savedStart));
        buildScreen();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        page.setPadding(dp(20), dp(20), dp(20), dp(32));
        page.setBackgroundColor(BACKGROUND);
        scroll.addView(page);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            scroll.setPadding(
                    insets.getSystemWindowInsetLeft(),
                    insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),
                    insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(scroll);

        TextView brand = text(getString(R.string.app_name), 28, GOLD, true);
        brand.setGravity(Gravity.CENTER);
        page.addView(brand);
        TextView tagline = text(getString(R.string.tagline), 15, Color.LTGRAY, false);
        tagline.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams taglineParams = matchWrap();
        taglineParams.bottomMargin = dp(18);
        page.addView(tagline, taglineParams);

        LinearLayout overview = card();
        overview.setGravity(Gravity.CENTER);
        dayLabel = text("", 22, Color.WHITE, true);
        dayLabel.setGravity(Gravity.CENTER);
        overview.addView(dayLabel, matchWrap());
        pointsLabel = text("", 18, GOLD, true);
        pointsLabel.setGravity(Gravity.CENTER);
        addVerticalSpace(overview, 6);
        overview.addView(pointsLabel, matchWrap());
        todayProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        todayProgress.setMax(TASK_COUNT);
        todayProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(GOLD));
        todayProgress.setProgressBackgroundTintList(
                android.content.res.ColorStateList.valueOf(Color.rgb(66, 68, 70)));
        LinearLayout.LayoutParams progressParams = matchWrap();
        progressParams.topMargin = dp(14);
        overview.addView(todayProgress, progressParams);
        progressLabel = text("", 14, Color.LTGRAY, false);
        progressLabel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams progressTextParams = matchWrap();
        progressTextParams.topMargin = dp(8);
        overview.addView(progressLabel, progressTextParams);
        addCardToPage(overview);

        addSectionTitle(R.string.today_tasks_title);
        for (int category = 0; category < TASKS.length; category++) {
            TextView categoryTitle = text(getString(CATEGORY_NAMES[category]), 17, GOLD, true);
            LinearLayout.LayoutParams categoryParams = matchWrap();
            categoryParams.topMargin = dp(14);
            categoryParams.bottomMargin = dp(5);
            page.addView(categoryTitle, categoryParams);
            for (int task = 0; task < TASKS[category].length; task++) {
                addTask(category, task, getString(TASKS[category][task]));
            }
        }

        addSectionTitle(R.string.statistics_title);
        LinearLayout statisticsCard = card();
        statsLabel = text("", 15, Color.WHITE, false);
        statsLabel.setLineSpacing(dp(7), 1f);
        statisticsCard.addView(statsLabel, matchWrap());
        addCardToPage(statisticsCard);

        addSectionTitle(R.string.reminders_title);
        addReminderCard();

        addSectionTitle(R.string.backup_title);
        addBackupCard();

        Button reset = button(R.string.reset_challenge);
        LinearLayout.LayoutParams resetParams = matchWrap();
        resetParams.topMargin = dp(24);
        page.addView(reset, resetParams);
        reset.setOnClickListener(view -> confirmReset());
        updateSummary();
    }

    private void addTask(int category, int task, String label) {
        CheckBox checkBox = new CheckBox(this);
        checkBox.setText(label);
        checkBox.setTextColor(Color.WHITE);
        checkBox.setTextSize(15);
        checkBox.setMinHeight(dp(54));
        checkBox.setPadding(dp(12), dp(7), dp(12), dp(7));
        checkBox.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        checkBox.setButtonTintList(new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{GOLD, Color.LTGRAY}));
        checkBox.setBackground(roundedBackground(CARD, 14));
        LinearLayout.LayoutParams params = matchWrap();
        params.bottomMargin = dp(7);
        page.addView(checkBox, params);

        String key = taskKey(category, task, today);
        checkBox.setChecked(preferences.getBoolean(key, false));
        checkBox.setOnCheckedChangeListener((button, checked) -> {
            preferences.edit().putBoolean(key, checked).apply();
            updateSummary();
        });
    }

    private void addReminderCard() {
        LinearLayout container = card();
        reminderSwitch = new Switch(this);
        reminderSwitch.setText(R.string.daily_reminder);
        reminderSwitch.setTextColor(Color.WHITE);
        reminderSwitch.setTextSize(15);
        reminderSwitch.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        reminderSwitch.setChecked(preferences.getBoolean("reminder_enabled", false));
        container.addView(reminderSwitch, matchWrap());

        reminderTimeLabel = text("", 15, GOLD, true);
        reminderTimeLabel.setGravity(Gravity.CENTER);
        reminderTimeLabel.setPadding(0, dp(14), 0, dp(4));
        container.addView(reminderTimeLabel, matchWrap());
        updateReminderTimeLabel();
        reminderTimeLabel.setOnClickListener(view -> showTimePicker());
        reminderSwitch.setOnCheckedChangeListener((button, enabled) -> {
            if (enabled && Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        NOTIFICATION_PERMISSION_REQUEST);
                return;
            }
            saveReminderSetting(enabled);
        });
        addCardToPage(container);
    }

    private void addBackupCard() {
        LinearLayout container = card();
        TextView description = text(getString(R.string.backup_description), 14, Color.LTGRAY, false);
        container.addView(description, matchWrap());
        Button export = button(R.string.export_backup);
        LinearLayout.LayoutParams exportParams = matchWrap();
        exportParams.topMargin = dp(14);
        container.addView(export, exportParams);
        export.setOnClickListener(view -> startExport());
        Button restore = button(R.string.import_backup);
        LinearLayout.LayoutParams restoreParams = matchWrap();
        restoreParams.topMargin = dp(9);
        container.addView(restore, restoreParams);
        restore.setOnClickListener(view -> startImport());
        addCardToPage(container);
    }

    private void updateSummary() {
        int completedToday = completedTasks(today);
        int challengeDay = Math.min(90, Math.max(1, daysBetween(challengeStart, today) + 1));
        dayLabel.setText(getString(R.string.day_of_90, challengeDay));
        pointsLabel.setText(getString(R.string.today_points, completedToday * 10));
        todayProgress.setProgress(completedToday);
        progressLabel.setText(getString(
                R.string.today_progress, completedToday * 10, TASK_COUNT - completedToday));
        statsLabel.setText(buildStatistics());
    }

    private String buildStatistics() {
        int totalTasks = 0;
        int fullyCompletedDays = 0;
        Calendar date = (Calendar) challengeStart.clone();
        int elapsedDays = Math.min(90, Math.max(0, daysBetween(challengeStart, today)));
        for (int offset = 0; offset <= elapsedDays; offset++) {
            int done = completedTasks(date);
            totalTasks += done;
            if (done == TASK_COUNT) {
                fullyCompletedDays++;
            }
            date.add(Calendar.DAY_OF_YEAR, 1);
        }

        int weekTasks = 0;
        Calendar weekDate = (Calendar) today.clone();
        weekDate.add(Calendar.DAY_OF_YEAR, -6);
        for (int offset = 0; offset < 7; offset++) {
            if (daysBetween(challengeStart, weekDate) >= 0) {
                weekTasks += completedTasks(weekDate);
            }
            weekDate.add(Calendar.DAY_OF_YEAR, 1);
        }

        return getString(R.string.stats_summary,
                totalTasks, totalTasks * 10, fullyCompletedDays, weekTasks * 10 / 7);
    }

    private int completedTasks(Calendar date) {
        int count = 0;
        for (int category = 0; category < TASKS.length; category++) {
            for (int task = 0; task < TASKS[category].length; task++) {
                if (preferences.getBoolean(taskKey(category, task, date), false)) {
                    count++;
                }
            }
        }
        return count;
    }

    private String taskKey(int category, int task, Calendar date) {
        return "task_" + dayKey(date) + "_" + category + "_" + task;
    }

    private String dayKey(Calendar date) {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(date.getTime());
    }

    private int daysBetween(Calendar start, Calendar end) {
        Calendar cursor = (Calendar) start.clone();
        cursor = startOfDay(cursor);
        Calendar target = startOfDay((Calendar) end.clone());
        int days = 0;
        while (cursor.before(target) && days < 1000) {
            cursor.add(Calendar.DAY_OF_YEAR, 1);
            days++;
        }
        return cursor.equals(target) ? days : cursor.after(target) ? -1 : days;
    }

    private Calendar startOfDay(Calendar date) {
        Calendar result = (Calendar) date.clone();
        result.set(Calendar.HOUR_OF_DAY, 0);
        result.set(Calendar.MINUTE, 0);
        result.set(Calendar.SECOND, 0);
        result.set(Calendar.MILLISECOND, 0);
        return result;
    }

    private Calendar calendarAt(long millis) {
        Calendar result = Calendar.getInstance();
        result.setTimeInMillis(millis);
        return result;
    }

    private void saveReminderSetting(boolean enabled) {
        preferences.edit().putBoolean("reminder_enabled", enabled).apply();
        if (enabled) {
            ReminderScheduler.schedule(this);
        } else {
            ReminderScheduler.cancel(this);
        }
        Toast.makeText(this,
                enabled ? R.string.reminder_enabled_message : R.string.reminder_disabled_message,
                Toast.LENGTH_SHORT).show();
    }

    private void showTimePicker() {
        int hour = preferences.getInt("reminder_hour", 20);
        int minute = preferences.getInt("reminder_minute", 0);
        new TimePickerDialog(this, (picker, selectedHour, selectedMinute) -> {
            preferences.edit()
                    .putInt("reminder_hour", selectedHour)
                    .putInt("reminder_minute", selectedMinute)
                    .apply();
            updateReminderTimeLabel();
            if (preferences.getBoolean("reminder_enabled", false)) {
                ReminderScheduler.schedule(this);
            }
        }, hour, minute, true).show();
    }

    private void updateReminderTimeLabel() {
        int hour = preferences.getInt("reminder_hour", 20);
        int minute = preferences.getInt("reminder_minute", 0);
        reminderTimeLabel.setText(getString(R.string.reminder_time, hour, minute));
    }

    private void startExport() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "qimma-backup.json");
        startActivityForResult(intent, EXPORT_REQUEST);
    }

    private void startImport() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        startActivityForResult(intent, IMPORT_REQUEST);
    }

    private JSONObject createBackup() throws JSONException {
        JSONObject backup = new JSONObject();
        backup.put("formatVersion", 1);
        backup.put("exportedAt", System.currentTimeMillis());
        JSONObject values = new JSONObject();
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            Object value = entry.getValue();
            if (value instanceof Boolean || value instanceof String
                    || value instanceof Integer || value instanceof Long
                    || value instanceof Float) {
                values.put(entry.getKey(), value);
            }
        }
        backup.put("preferences", values);
        return backup;
    }

    private void writeBackup(Uri destination) throws IOException, JSONException {
        try (OutputStream output = getContentResolver().openOutputStream(destination)) {
            if (output == null) {
                throw new IOException("Unable to open the selected backup destination");
            }
            output.write(createBackup().toString(2).getBytes(StandardCharsets.UTF_8));
        }
    }

    private JSONObject readBackup(Uri source) throws IOException, JSONException {
        try (InputStream input = getContentResolver().openInputStream(source);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (input == null) {
                throw new IOException("Unable to open the selected backup file");
            }
            byte[] buffer = new byte[4096];
            int total = 0;
            int bytesRead;
            while ((bytesRead = input.read(buffer)) != -1) {
                total += bytesRead;
                if (total > 1024 * 1024) {
                    throw new IOException("Backup file is larger than 1 MB");
                }
                output.write(buffer, 0, bytesRead);
            }
            return new JSONObject(new String(output.toByteArray(), StandardCharsets.UTF_8));
        }
    }

    private void restoreBackup(JSONObject backup) throws JSONException {
        if (backup.optInt("formatVersion", -1) != 1
                || !(backup.opt("preferences") instanceof JSONObject)) {
            throw new JSONException("Unsupported or invalid QIMMA backup");
        }
        JSONObject values = backup.getJSONObject("preferences");
        if (!values.has("start_date") || !(values.opt("start_date") instanceof Number)
                || values.getLong("start_date") <= 0L) {
            throw new JSONException("Backup does not contain a valid challenge start date");
        }

        SharedPreferences.Editor editor = preferences.edit().clear();
        java.util.Iterator<String> keys = values.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            Object value = values.get(key);
            if ("start_date".equals(key) && value instanceof Number) {
                editor.putLong(key, ((Number) value).longValue());
            } else if (value instanceof Boolean) {
                editor.putBoolean(key, (Boolean) value);
            } else if (value instanceof String) {
                editor.putString(key, (String) value);
            } else if (value instanceof Integer) {
                editor.putInt(key, (Integer) value);
            } else if (value instanceof Long) {
                editor.putLong(key, (Long) value);
            } else if (value instanceof Number) {
                editor.putFloat(key, ((Number) value).floatValue());
            } else {
                throw new JSONException("Backup contains an unsupported value");
            }
        }
        editor.apply();
        if (preferences.getBoolean("reminder_enabled", false)) {
            ReminderScheduler.schedule(this);
        } else {
            ReminderScheduler.cancel(this);
        }
        recreate();
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.reset_title)
                .setMessage(R.string.reset_confirmation)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.reset_confirm, (dialog, which) -> {
                    preferences.edit().clear().putLong("start_date", today.getTimeInMillis()).apply();
                    ReminderScheduler.cancel(this);
                    recreate();
                })
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        try {
            if (requestCode == EXPORT_REQUEST) {
                writeBackup(data.getData());
                Toast.makeText(this, R.string.backup_exported, Toast.LENGTH_LONG).show();
            } else if (requestCode == IMPORT_REQUEST) {
                JSONObject backup = readBackup(data.getData());
                new AlertDialog.Builder(this)
                        .setTitle(R.string.import_confirmation_title)
                        .setMessage(R.string.import_confirmation)
                        .setNegativeButton(R.string.cancel, null)
                        .setPositiveButton(R.string.import_confirm, (dialog, which) -> {
                            try {
                                restoreBackup(backup);
                                Toast.makeText(this, R.string.backup_restored, Toast.LENGTH_LONG).show();
                            } catch (JSONException exception) {
                                showBackupError(exception);
                            }
                        })
                        .show();
            }
        } catch (IOException | JSONException exception) {
            showBackupError(exception);
        }
    }

    private void showBackupError(Exception exception) {
        Toast.makeText(this,
                getString(R.string.backup_error, exception.getLocalizedMessage()),
                Toast.LENGTH_LONG).show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == NOTIFICATION_PERMISSION_REQUEST) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                saveReminderSetting(true);
            } else {
                reminderSwitch.setChecked(false);
                Toast.makeText(this, R.string.notification_permission_required, Toast.LENGTH_LONG).show();
            }
        }
    }

    private void addSectionTitle(int title) {
        TextView heading = text(getString(title), 20, Color.WHITE, true);
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(20);
        params.bottomMargin = dp(8);
        page.addView(heading, params);
    }

    private LinearLayout card() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        container.setPadding(dp(16), dp(15), dp(16), dp(15));
        container.setBackground(roundedBackground(CARD, 18));
        return container;
    }

    private void addCardToPage(View view) {
        LinearLayout.LayoutParams params = matchWrap();
        params.bottomMargin = dp(8);
        page.addView(view, params);
    }

    private void addVerticalSpace(LinearLayout parent, int height) {
        View space = new View(this);
        parent.addView(space, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.RIGHT);
        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    private Button button(int title) {
        Button button = new Button(this);
        button.setText(title);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(Color.rgb(71, 74, 77)));
        return button;
    }

    private GradientDrawable roundedBackground(int color, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(radius));
        return background;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
