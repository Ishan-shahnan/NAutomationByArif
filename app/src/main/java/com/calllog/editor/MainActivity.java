package com.calllog.editor;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.CallLog;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;
    private Button btnBulkAdd;
    private Button btnDeleteAll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnBulkAdd = findViewById(R.id.btnBulkAdd);
        btnDeleteAll = findViewById(R.id.btnDeleteAll);

        btnBulkAdd.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, BulkAddActivity.class);
            startActivity(intent);
        });

        btnDeleteAll.setOnClickListener(v -> {
            if (checkPermissions()) {
                showDeleteAllConfirmation();
            } else {
                requestPermissions();
            }
        });

        if (!checkPermissions()) {
            requestPermissions();
        }
    }

    private boolean checkPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CALL_LOG) == PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestPermissions() {
        ActivityCompat.requestPermissions(this,
                new String[]{
                        Manifest.permission.READ_CALL_LOG,
                        Manifest.permission.WRITE_CALL_LOG,
                        Manifest.permission.READ_CONTACTS
                },
                PERMISSION_REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (!allGranted) {
                Toast.makeText(this, "Permissions are required to modify call logs", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void showDeleteAllConfirmation() {
        new AlertDialog.Builder(this, R.style.AlertDialogTheme)
                .setTitle("Delete All Call Logs")
                .setMessage("Are you sure you want to delete ALL call logs from your device? This cannot be undone.")
                .setPositiveButton("Delete All", (dialog, which) -> deleteAllCallLogs())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteAllCallLogs() {
        try {
            int deleted = getContentResolver().delete(
                    CallLog.Calls.CONTENT_URI,
                    null,
                    null
            );
            Toast.makeText(this, "Deleted " + deleted + " call logs", Toast.LENGTH_LONG).show();
        } catch (SecurityException e) {
            Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
        }
    }
}
