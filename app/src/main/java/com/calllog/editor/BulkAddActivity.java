package com.calllog.editor;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ContentValues;
import android.os.Bundle;
import android.provider.CallLog;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

public class BulkAddActivity extends AppCompatActivity {

    private EditText etPhoneNumbers, etMinDuration, etMaxDuration;
    private Button btnBaseDate, btnBaseTime, btnGenerate;
    private TextView tvBaseTime;
    private AutoCompleteTextView spinnerCallType;
    private Toolbar toolbar;

    private Calendar baseCalendar;
    private SimpleDateFormat displayFormat;

    // Call types restricted to incoming or outgoing
    private String[] callTypes = {"Random (In/Out)", "Incoming", "Outgoing"};
    private int[] callTypeValues = {-1, 1, 2}; // -1 for random

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bulk_add);

        initViews();
        setupToolbar();
        setupCallTypeSpinner();
        setupListeners();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        etPhoneNumbers = findViewById(R.id.etPhoneNumbers);
        btnBaseDate = findViewById(R.id.btnBaseDate);
        btnBaseTime = findViewById(R.id.btnBaseTime);
        tvBaseTime = findViewById(R.id.tvBaseTime);
        etMinDuration = findViewById(R.id.etMinDuration);
        etMaxDuration = findViewById(R.id.etMaxDuration);
        spinnerCallType = findViewById(R.id.spinnerCallType);
        btnGenerate = findViewById(R.id.btnGenerate);

        baseCalendar = Calendar.getInstance();
        baseCalendar.set(Calendar.HOUR_OF_DAY, 12);
        baseCalendar.set(Calendar.MINUTE, 0);

        displayFormat = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
        updateDateDisplay();
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupCallTypeSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, callTypes);
        spinnerCallType.setAdapter(adapter);
        spinnerCallType.setText(callTypes[0], false); // Default to Random
    }

    private void setupListeners() {
        btnBaseDate.setOnClickListener(v -> showDatePicker());
        btnBaseTime.setOnClickListener(v -> showTimePicker());
        btnGenerate.setOnClickListener(v -> generateCallLogs());
    }

    private void showDatePicker() {
        DatePickerDialog picker = new DatePickerDialog(this,
                R.style.DatePickerTheme,
                (view, year, month, dayOfMonth) -> {
                    baseCalendar.set(Calendar.YEAR, year);
                    baseCalendar.set(Calendar.MONTH, month);
                    baseCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateDateDisplay();
                },
                baseCalendar.get(Calendar.YEAR),
                baseCalendar.get(Calendar.MONTH),
                baseCalendar.get(Calendar.DAY_OF_MONTH)
        );
        picker.show();
    }

    private void showTimePicker() {
        TimePickerDialog picker = new TimePickerDialog(this,
                (view, hourOfDay, minute) -> {
                    baseCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    baseCalendar.set(Calendar.MINUTE, minute);
                    updateDateDisplay();
                },
                baseCalendar.get(Calendar.HOUR_OF_DAY),
                baseCalendar.get(Calendar.MINUTE),
                false // 12 hour format
        );
        picker.show();
    }

    private void updateDateDisplay() {
        String str = displayFormat.format(baseCalendar.getTime());
        tvBaseTime.setText("Base Time: " + str);
    }

    private void generateCallLogs() {
        String baseNumbersStr = etPhoneNumbers.getText().toString().trim();
        if (baseNumbersStr.isEmpty()) {
            etPhoneNumbers.setError("Please enter phone numbers");
            return;
        }

        long minDur = parseLong(etMinDuration.getText().toString());
        long maxDur = parseLong(etMaxDuration.getText().toString());
        if (minDur > maxDur || minDur < 0) {
            Toast.makeText(this, "Invalid duration range", Toast.LENGTH_SHORT).show();
            return;
        }

        // Parse numbers separated by newlines
        String[] numbersArray = baseNumbersStr.split("\n");
        int totalNumbers = 0;
        for (String num : numbersArray) {
            if (!num.trim().isEmpty()) totalNumbers++;
        }

        if (totalNumbers == 0) {
             etPhoneNumbers.setError("Please enter at least one phone number");
             return;
        }

        int selectedTypeOption = -1;
        String selectedStr = spinnerCallType.getText().toString();
        for (int i = 0; i < callTypes.length; i++) {
            if (callTypes[i].equals(selectedStr)) {
                selectedTypeOption = callTypeValues[i];
                break;
            }
        }

        Random random = new Random();
        int successCount = 0;
        
        long currentTrackingMillis = baseCalendar.getTimeInMillis();

        for (int i = 0; i < numbersArray.length; i++) {
            String num = numbersArray[i].trim();
            if (num.isEmpty()) continue;

            long actualDurationSecs = minDur;
            if (maxDur > minDur) {
                actualDurationSecs = minDur + (long)(random.nextDouble() * ((maxDur - minDur) + 1));
            }
            long durationMillis = actualDurationSecs * 1000L;

            int actualCallType = selectedTypeOption;
            if (actualCallType == -1) {
                // Incoming = 1, Outgoing = 2
                actualCallType = random.nextBoolean() ? 1 : 2;
            }

            ContentValues values = new ContentValues();
            values.put(CallLog.Calls.NUMBER, num);
            values.put(CallLog.Calls.TYPE, actualCallType);
            values.put(CallLog.Calls.DATE, currentTrackingMillis);
            values.put(CallLog.Calls.DURATION, actualDurationSecs);
            values.put(CallLog.Calls.NEW, 1);

            String contactName = ContactUtils.getContactName(this, num);
            if (contactName != null) {
                values.put(CallLog.Calls.CACHED_NAME, contactName);
            }

            try {
                getContentResolver().insert(CallLog.Calls.CONTENT_URI, values);
                successCount++;
            } catch (SecurityException e) {
                Toast.makeText(this, "Permission denied to write call logs", Toast.LENGTH_SHORT).show();
                return;
            }

            // Fast-forward to the end of this call, plus a random gap of 1 to 3 minutes
            long gapSecs = 60 + random.nextInt(121); // 60 to 180 seconds
            currentTrackingMillis += durationMillis + (gapSecs * 1000L);
        }

        Toast.makeText(this, "Successfully sequentially stacked " + successCount + " call logs!", Toast.LENGTH_LONG).show();
        finish();
    }

    private long parseLong(String val) {
        try {
            return Long.parseLong(val.trim());
        } catch(Exception e) {
            return 0;
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
