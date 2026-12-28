package com.qimma.app;

import android.app.Instrumentation;
import android.test.ActivityInstrumentationTestCase2;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import org.json.JSONObject;

import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class ChallengeActivityTest extends ActivityInstrumentationTestCase2<ChallengeActivity> {
    public ChallengeActivityTest() {
        super(ChallengeActivity.class);
    }

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        getInstrumentation().getTargetContext()
                .getSharedPreferences("qimma_data", 0).edit().clear().commit();
    }

    public void testWeightedScoringNotesAndLocalPersistence() throws Throwable {
        ChallengeActivity activity = getActivity();
        CheckBox marketingPlan = checkBox(activity, 0, 0);
        CheckBox marketingReview = checkBox(activity, 0, 1);

        getInstrumentation().runOnMainSync(() -> {
            marketingPlan.performClick();
            marketingReview.performClick();
        });
        getInstrumentation().waitForIdleSync();
        assertNotNull(findText(activity.getWindow().getDecorView(),
                activity.getString(R.string.today_points, 25)));

        int[] cumulativeCategoryPoints = {50, 65, 80, 100};
        for (int category = 1; category < 5; category++) {
            final int selectedCategory = category;
            getInstrumentation().runOnMainSync(() -> {
                for (int task = 0; task < 2; task++) {
                    checkBox(activity, selectedCategory, task).performClick();
                }
            });
            getInstrumentation().waitForIdleSync();
            assertNotNull(findText(activity.getWindow().getDecorView(),
                    activity.getString(R.string.today_points,
                            cumulativeCategoryPoints[category - 1])));
        }

        EditText notes = (EditText) findTag(activity, "daily-notes");
        assertNotNull(notes);
        getInstrumentation().runOnMainSync(() -> notes.setText("Progress noted locally"));

        String date = new SimpleDateFormat("yyyyMMdd", Locale.US)
                .format(Calendar.getInstance().getTime());
        assertEquals("Progress noted locally",
                activity.getSharedPreferences("qimma_data", 0)
                        .getString("note_" + date, null));
        assertTrue(activity.getSharedPreferences("qimma_data", 0)
                .getBoolean("task_" + date + "_0_0", false));

        Instrumentation.ActivityMonitor monitor = getInstrumentation()
                .addMonitor(ChallengeActivity.class.getName(), null, false);
        getInstrumentation().runOnMainSync(activity::recreate);
        ChallengeActivity recreated = (ChallengeActivity) getInstrumentation()
                .waitForMonitorWithTimeout(monitor, 10_000);
        getInstrumentation().removeMonitor(monitor);
        assertNotNull("Activity did not restart", recreated);
        getInstrumentation().waitForIdleSync();

        EditText restoredNotes = (EditText) findTag(recreated, "daily-notes");
        assertNotNull(restoredNotes);
        assertEquals("Progress noted locally", restoredNotes.getText().toString());
        assertTrue(checkBox(recreated, 0, 0).isChecked());
        assertNotNull(findText(recreated.getWindow().getDecorView(),
                recreated.getString(R.string.today_points, 100)));

        Method createBackup = ChallengeActivity.class.getDeclaredMethod("createBackup");
        createBackup.setAccessible(true);
        JSONObject backup = (JSONObject) createBackup.invoke(recreated);
        assertEquals("Progress noted locally",
                backup.getJSONObject("preferences").getString("note_" + date));

        recreated.getSharedPreferences("qimma_data", 0).edit()
                .putBoolean("task_" + date + "_0_0", false)
                .putString("note_" + date, "changed after backup")
                .commit();
        Instrumentation.ActivityMonitor restoreMonitor = getInstrumentation()
                .addMonitor(ChallengeActivity.class.getName(), null, false);
        Method restoreBackup = ChallengeActivity.class.getDeclaredMethod(
                "restoreBackup", JSONObject.class);
        restoreBackup.setAccessible(true);
        final Exception[] restoreFailure = new Exception[1];
        getInstrumentation().runOnMainSync(() -> {
            try {
                restoreBackup.invoke(recreated, backup);
            } catch (Exception exception) {
                restoreFailure[0] = exception;
            }
        });
        assertNull(restoreFailure[0]);
        ChallengeActivity restored = (ChallengeActivity) getInstrumentation()
                .waitForMonitorWithTimeout(restoreMonitor, 10_000);
        getInstrumentation().removeMonitor(restoreMonitor);
        assertNotNull("Backup restore did not reopen the activity", restored);
        getInstrumentation().waitForIdleSync();
        assertEquals("Progress noted locally",
                restored.getSharedPreferences("qimma_data", 0)
                        .getString("note_" + date, null));
        assertTrue(checkBox(restored, 0, 0).isChecked());
    }

    public void testBootBroadcastReschedulesEnabledReminder() {
        ChallengeActivity activity = getActivity();
        activity.getSharedPreferences("qimma_data", 0).edit()
                .putBoolean("reminder_enabled", true)
                .putInt("reminder_hour", 20)
                .putInt("reminder_minute", 0)
                .commit();
        new ReminderReceiver().onReceive(activity, new Intent(Intent.ACTION_BOOT_COMPLETED));
        assertTrue(activity.getSharedPreferences("qimma_data", 0)
                .getBoolean("reminder_enabled", false));
        ReminderScheduler.cancel(activity);
    }

    private CheckBox checkBox(ChallengeActivity activity, int category, int task) {
        View view = findTag(activity, "task-checkbox-" + category + "-" + task);
        assertNotNull("Missing task " + category + "-" + task, view);
        assertTrue(view instanceof CheckBox);
        return (CheckBox) view;
    }

    private View findTag(ChallengeActivity activity, String tag) {
        return activity.getWindow().getDecorView().findViewWithTag(tag);
    }

    private TextView findText(View view, String expected) {
        if (view instanceof TextView && expected.contentEquals(((TextView) view).getText())) {
            return (TextView) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                TextView match = findText(group.getChildAt(index), expected);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }
}
