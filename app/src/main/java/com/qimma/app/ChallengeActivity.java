package com.qimma.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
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
import java.util.TimeZone;

public class ChallengeActivity extends Activity {
    private static final int GOLD = Color.rgb(207, 170, 61);
    private static final int BACKGROUND = Color.rgb(13, 14, 16);
    private static final int CARD = Color.rgb(30, 32, 35);
    private static final int MUTED = Color.rgb(163, 165, 168);
    private static final int TASK_COUNT = 10;
    private static final int CHALLENGE_DAYS = 90;
    private static final int EXPORT_REQUEST = 41;
    private static final int IMPORT_REQUEST = 42;
    private static final int NOTIFICATION_PERMISSION_REQUEST = 43;

    private static final int[][] TASKS = {
            {R.string.task_marketing_plan, R.string.task_marketing_campaign},
            {R.string.task_fitness_train, R.string.task_fitness_food},
            {R.string.task_courage_step, R.string.task_courage_face},
            {R.string.task_mind_learn, R.string.task_mind_reflect},
            {R.string.task_discipline_start, R.string.task_discipline_review}
    };
    private static final int[] CATEGORY_NAMES = {
            R.string.category_marketing, R.string.category_fitness, R.string.category_courage,
            R.string.category_mind, R.string.category_discipline
    };
    private static final int[] CATEGORY_WEIGHTS = {25, 25, 15, 15, 20};
    private static final int[][] TASK_POINTS = {
            {13, 12}, {13, 12}, {8, 7}, {8, 7}, {10, 10}
    };

    private SharedPreferences preferences;
    private LinearLayout page;
    private TextView dayLabel;
    private TextView pointsLabel;
    private TextView progressLabel;
    private TextView comparisonLabel;
    private TextView statisticsLabel;
    private TextView[] categoryLabels;
    private ProgressBar dailyProgress;
    private ProgressBar challengeProgress;
    private WeeklyChart weeklyChart;
    private Switch reminderSwitch;
    private TextView reminderTimeLabel;
    private Calendar challengeStart;
    private Calendar today;
    private int layoutDirection;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        preferences = getSharedPreferences("qimma_data", MODE_PRIVATE);
        layoutDirection = getResources().getConfiguration().getLayoutDirection();
        today = startOfDay(Calendar.getInstance());
        long startMillis = preferences.getLong("start_date", 0L);
        if (startMillis <= 0L) {
            startMillis = today.getTimeInMillis();
            preferences.edit().putLong("start_date", startMillis).apply();
        }
        challengeStart = startOfDay(calendarAt(startMillis));
        buildScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (preferences != null && page != null) {
            Calendar currentDay = startOfDay(Calendar.getInstance());
            if (!dayKey(currentDay).equals(dayKey(today))) {
                today = currentDay;
                buildScreen();
            }
        }
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutDirection(layoutDirection);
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
        TextView tagline = text(getString(R.string.tagline), 15, MUTED, false);
        tagline.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams taglineParams = matchWrap();
        taglineParams.bottomMargin = dp(18);
        page.addView(tagline, taglineParams);

        addSectionTitle(R.string.challenge_progress_title);
        LinearLayout overview = card();
        overview.setGravity(Gravity.CENTER);
        dayLabel = text("", 22, Color.WHITE, true);
        dayLabel.setGravity(Gravity.CENTER);
        overview.addView(dayLabel, matchWrap());
        challengeProgress = progressBar(CHALLENGE_DAYS);
        LinearLayout.LayoutParams challengeBarParams = matchWrap();
        challengeBarParams.topMargin = dp(12);
        overview.addView(challengeProgress, challengeBarParams);
        pointsLabel = text("", 19, GOLD, true);
        pointsLabel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams pointsParams = matchWrap();
        pointsParams.topMargin = dp(18);
        overview.addView(pointsLabel, pointsParams);
        dailyProgress = progressBar(100);
        LinearLayout.LayoutParams dailyBarParams = matchWrap();
        dailyBarParams.topMargin = dp(12);
        overview.addView(dailyProgress, dailyBarParams);
        progressLabel = text("", 14, MUTED, false);
        progressLabel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams progressTextParams = matchWrap();
        progressTextParams.topMargin = dp(8);
        overview.addView(progressLabel, progressTextParams);
        addCardToPage(overview);

        addSectionTitle(R.string.today_tasks_title);
        categoryLabels = new TextView[TASKS.length];
        for (int category = 0; category < TASKS.length; category++) {
            TextView heading = text("", 16, GOLD, true);
            LinearLayout.LayoutParams headingParams = matchWrap();
            headingParams.topMargin = dp(14);
            headingParams.bottomMargin = dp(5);
            page.addView(heading, headingParams);
            categoryLabels[category] = heading;
            for (int task = 0; task < TASKS[category].length; task++) {
                addTask(category, task, getString(TASKS[category][task]));
            }
        }

        addSectionTitle(R.string.notes_title);
        addDailyNotes();

        addSectionTitle(R.string.yesterday_title);
        LinearLayout comparisonCard = card();
        comparisonLabel = text("", 15, Color.WHITE, false);
        comparisonCard.addView(comparisonLabel, matchWrap());
        addCardToPage(comparisonCard);

        addSectionTitle(R.string.statistics_title);
        LinearLayout statisticsCard = card();
        statisticsLabel = text("", 14, Color.WHITE, false);
        statisticsLabel.setLineSpacing(dp(6), 1f);
        statisticsCard.addView(statisticsLabel, matchWrap());
        TextView graphTitle = text(getString(R.string.weekly_chart_title), 14, GOLD, true);
        LinearLayout.LayoutParams graphTitleParams = matchWrap();
        graphTitleParams.topMargin = dp(14);
        statisticsCard.addView(graphTitle, graphTitleParams);
        weeklyChart = new WeeklyChart(this);
        weeklyChart.setContentDescription(getString(R.string.weekly_chart_accessibility));
        statisticsCard.addView(weeklyChart,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(150)));
        addCardToPage(statisticsCard);

        addSectionTitle(R.string.reminders_title);
        addReminderCard();

        addSectionTitle(R.string.backup_title);
        addBackupCard();

        Button reset = button(R.string.reset_challenge);
        LinearLayout.LayoutParams resetParams = matchWrap();
        resetParams.topMargin = dp(22);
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
        checkBox.setLayoutDirection(layoutDirection);
        checkBox.setTag("task-checkbox-" + category + "-" + task);
        checkBox.setButtonTintList(new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{GOLD, MUTED}));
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

    private void addDailyNotes() {
        LinearLayout notesCard = card();
        EditText notes = new EditText(this);
        notes.setTag("daily-notes");
        notes.setMinLines(4);
        notes.setGravity(Gravity.TOP | Gravity.START);
        notes.setTextSize(15);
        notes.setTextColor(Color.WHITE);
        notes.setHintTextColor(MUTED);
        notes.setHint(R.string.notes_hint);
        notes.setPadding(dp(12), dp(12), dp(12), dp(12));
        notes.setBackground(roundedBackground(Color.rgb(21, 23, 25), 12));
        notes.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        notes.setLayoutDirection(layoutDirection);
        notes.setText(preferences.getString(noteKey(today), ""));
        notesCard.addView(notes, matchWrap());
        notes.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                preferences.edit().putString(noteKey(today), value.toString()).apply();
            }

            @Override
            public void afterTextChanged(Editable value) {
            }
        });
        addCardToPage(notesCard);
    }

    private void addReminderCard() {
        LinearLayout container = card();
        reminderSwitch = new Switch(this);
        reminderSwitch.setTag("reminder-switch");
        reminderSwitch.setText(R.string.daily_reminder);
        reminderSwitch.setTextColor(Color.WHITE);
        reminderSwitch.setTextSize(15);
        reminderSwitch.setLayoutDirection(layoutDirection);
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
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        NOTIFICATION_PERMISSION_REQUEST);
                return;
            }
            saveReminderSetting(enabled);
        });
        addCardToPage(container);
    }

    private void addBackupCard() {
        LinearLayout container = card();
        TextView description = text(getString(R.string.backup_description), 14, MUTED, false);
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
        int elapsedDays = daysBetween(challengeStart, today);
        int challengeDay = elapsedDays < 0 ? 1
                : Math.min(CHALLENGE_DAYS, elapsedDays + 1);
        int todayPoints = pointsForDay(today);
        int completedToday = completedTasks(today);
        dayLabel.setText(getString(R.string.day_of_90, challengeDay));
        challengeProgress.setProgress(challengeDay);
        pointsLabel.setText(getString(R.string.today_points, todayPoints));
        dailyProgress.setProgress(todayPoints);
        progressLabel.setText(getString(
                R.string.today_progress, completedToday, TASK_COUNT - completedToday));

        for (int category = 0; category < CATEGORY_NAMES.length; category++) {
            categoryLabels[category].setText(getString(
                    R.string.category_points,
                    getString(CATEGORY_NAMES[category]),
                    pointsForCategory(category, today),
                    CATEGORY_WEIGHTS[category]));
        }

        Calendar yesterday = (Calendar) today.clone();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        int yesterdayPoints = pointsForDay(yesterday);
        int difference = todayPoints - yesterdayPoints;
        int indicator = difference == 0 ? R.string.change_even
                : difference > 0 ? R.string.change_up : R.string.change_down;
        comparisonLabel.setText(getString(
                R.string.yesterday_comparison, todayPoints, yesterdayPoints,
                Math.abs(difference), getString(indicator)));

        int daysRecorded = elapsedDays < 0 ? 0
                : Math.min(CHALLENGE_DAYS, elapsedDays + 1);
        int totalTasks = 0;
        int totalPoints = 0;
        int perfectDays = 0;
        for (int offset = 0; offset < daysRecorded; offset++) {
            Calendar date = (Calendar) challengeStart.clone();
            date.add(Calendar.DAY_OF_YEAR, offset);
            int done = completedTasks(date);
            totalTasks += done;
            totalPoints += pointsForDay(date);
            if (pointsForDay(date) == 100) {
                perfectDays++;
            }
        }
        int lastSevenPoints = 0;
        int[] scores = new int[7];
        String[] dates = new String[7];
        for (int index = 0; index < scores.length; index++) {
            Calendar date = (Calendar) today.clone();
            date.add(Calendar.DAY_OF_YEAR, index - 6);
            scores[index] = pointsForDay(date);
            lastSevenPoints += scores[index];
            dates[index] = new SimpleDateFormat("d", Locale.getDefault())
                    .format(date.getTime());
        }
        statisticsLabel.setText(getString(
                R.string.stats_summary, totalTasks, totalPoints, perfectDays,
                lastSevenPoints / 7, challengeDay, CHALLENGE_DAYS));
        weeklyChart.setData(scores, dates);
    }

    private int pointsForDay(Calendar date) {
        int points = 0;
        for (int category = 0; category < TASKS.length; category++) {
            points += pointsForCategory(category, date);
        }
        return points;
    }

    private int pointsForCategory(int category, Calendar date) {
        int points = 0;
        for (int task = 0; task < TASKS[category].length; task++) {
            if (preferences.getBoolean(taskKey(category, task, date), false)) {
                points += TASK_POINTS[category][task];
            }
        }
        return points;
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

    private String noteKey(Calendar date) {
        return "note_" + dayKey(date);
    }

    private String dayKey(Calendar date) {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(date.getTime());
    }

    private int daysBetween(Calendar start, Calendar end) {
        Calendar startDate = startOfDay(start);
        Calendar endDate = startOfDay(end);
        long startUtc = utcDay(startDate);
        long endUtc = utcDay(endDate);
        return (int) (endUtc - startUtc);
    }

    private long utcDay(Calendar localDate) {
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US);
        utc.clear();
        utc.set(localDate.get(Calendar.YEAR),
                localDate.get(Calendar.MONTH),
                localDate.get(Calendar.DAY_OF_MONTH));
        return utc.getTimeInMillis() / 86_400_000L;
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
        if (!(values.opt("start_date") instanceof Number)
                || values.getLong("start_date") <= 0L
                || values.getLong("start_date") > System.currentTimeMillis()) {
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
                    preferences.edit().clear()
                            .putLong("start_date", today.getTimeInMillis()).apply();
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
        String message = exception.getLocalizedMessage();
        Toast.makeText(this,
                getString(R.string.backup_error, message == null ? "" : message),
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

    private ProgressBar progressBar(int max) {
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(max);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(GOLD));
        bar.setProgressBackgroundTintList(
                android.content.res.ColorStateList.valueOf(Color.rgb(64, 66, 69)));
        return bar;
    }

    private void addSectionTitle(int title) {
        TextView heading = text(getString(title), 19, Color.WHITE, true);
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(20);
        params.bottomMargin = dp(8);
        page.addView(heading, params);
    }

    private LinearLayout card() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setLayoutDirection(layoutDirection);
        container.setPadding(dp(16), dp(15), dp(16), dp(15));
        container.setBackground(roundedBackground(CARD, 18));
        return container;
    }

    private void addCardToPage(View view) {
        LinearLayout.LayoutParams params = matchWrap();
        params.bottomMargin = dp(8);
        page.addView(view, params);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.END);
        view.setLayoutDirection(layoutDirection);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    private Button button(int title) {
        Button button = new Button(this);
        button.setText(title);
        button.setTextColor(Color.WHITE);
        button.setLayoutDirection(layoutDirection);
        button.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(Color.rgb(66, 69, 73)));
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

    private final class WeeklyChart extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float density = getResources().getDisplayMetrics().density;
        private int[] scores = new int[7];
        private String[] labels = new String[7];

        WeeklyChart(Activity context) {
            super(context);
            setLayoutDirection(layoutDirection);
            setMinimumHeight(dp(150));
        }

        void setData(int[] newScores, String[] newLabels) {
            scores = newScores.clone();
            labels = newLabels.clone();
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float width = getWidth();
            float height = getHeight();
            float sidePadding = 8f * density;
            float baseline = height - 23f * density;
            float maxBarHeight = height - 48f * density;
            float slot = (width - 2f * sidePadding) / scores.length;
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(10f * density);
            paint.setColor(MUTED);
            for (int index = 0; index < scores.length; index++) {
                float center = sidePadding + slot * (index + 0.5f);
                float barWidth = slot * 0.48f;
                float barHeight = maxBarHeight * scores[index] / 100f;
                paint.setColor(Color.rgb(62, 64, 67));
                canvas.drawRoundRect(center - barWidth / 2f, baseline - maxBarHeight,
                        center + barWidth / 2f, baseline, 5f * density, 5f * density, paint);
                paint.setColor(GOLD);
                if (barHeight > 0) {
                    canvas.drawRoundRect(center - barWidth / 2f, baseline - barHeight,
                            center + barWidth / 2f, baseline, 5f * density, 5f * density, paint);
                }
                paint.setColor(Color.WHITE);
                canvas.drawText(Integer.toString(scores[index]), center,
                        baseline - Math.max(barHeight, 4f * density) - 4f * density, paint);
                paint.setColor(MUTED);
                canvas.drawText(labels[index], center, height - 5f * density, paint);
            }
        }
    }
}
