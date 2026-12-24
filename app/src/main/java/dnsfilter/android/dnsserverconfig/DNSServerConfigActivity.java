package dnsfilter.android.dnsserverconfig;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.appbar.MaterialToolbar;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import dnsfilter.android.PaddedCheckBox;
import dnsfilter.android.R;

public class DNSServerConfigActivity extends AppCompatActivity implements DNSServerConfigView {

    private DNSServerConfigPresenter presenter;

    private PaddedCheckBox manualDNSCheck;

    private PaddedCheckBox manualDNSRawModeCheckbox;
    private ListView manualDNSList;
    private EditText manualDNSEditText;

    private PaddedCheckBox showCommentedLinesCheckbox;

    private Button restoreDefaultConfigurationButton;
    private ImageButton applyNewConfigurationButton;

    public static final Integer ACTIVITY_RESULT_CODE = 325;
    static TextView titleView = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        setContentView(R.layout.activitydnsserverconfig);

        MaterialToolbar topAppBar = findViewById(R.id.topAppBar);
        setSupportActionBar(topAppBar);

        View rootContainer = findViewById(R.id.rootContainer);
        if (rootContainer != null) {
            final int origLeft = topAppBar != null ? topAppBar.getPaddingLeft() : 0;
            final int origTop = topAppBar != null ? topAppBar.getPaddingTop() : 0;
            final int origRight = topAppBar != null ? topAppBar.getPaddingRight() : 0;
            final int origBottom = topAppBar != null ? topAppBar.getPaddingBottom() : 0;
            ViewCompat.setOnApplyWindowInsetsListener(rootContainer, (v, insets) -> {
                androidx.core.graphics.Insets bars = insets.getInsets(
                        WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime()
                );
                if (topAppBar != null) {
                    topAppBar.setPadding(
                            origLeft + bars.left,
                            origTop + bars.top,
                            origRight + bars.right,
                            origBottom
                    );
                }
                v.setPadding(bars.left, 0, bars.right, bars.bottom);
                return WindowInsetsCompat.CONSUMED;
            });
        }

        setupActionBar(topAppBar);
        findViews();

        presenter = new DNSServerConfigPresenterImpl(this, this, savedInstanceState);

        configureManualDNSValue();
        configureDNSList();
        configureRawMode();
        configureRestoreDefaultsButton();
        configureApplyNewConfigurationButton();
        configureShowCommentedLines();
        presenter.onChangedShowCommentedLinesCheckbox(showCommentedLinesCheckbox.isChecked());
    }

    private void setupActionBar(MaterialToolbar topAppBar) {
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.dnsCfgConfigDialogTitle);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        if (topAppBar != null) {
            topAppBar.setNavigationOnClickListener(v -> finish());
        }
    }

    private void findViews() {
        manualDNSList = findViewById(R.id.manualDNSList);
        manualDNSRawModeCheckbox = findViewById(R.id.manualDNSRawModeCheckbox);
        showCommentedLinesCheckbox = findViewById(R.id.showCommentedLinesCheckbox);
        manualDNSEditText = findViewById(R.id.manualDNSEditText);
        manualDNSCheck = findViewById(R.id.manualDNSCheck);
        restoreDefaultConfigurationButton = findViewById(R.id.restoreDefaultBtn);
        applyNewConfigurationButton = findViewById(R.id.applyNewConfigurationButton);
    }

    private void configureApplyNewConfigurationButton() {
        applyNewConfigurationButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                presenter.applyNewConfiguration(manualDNSRawModeCheckbox.isChecked(), manualDNSEditText.getText().toString());
            }
        });
    }

    private void configureManualDNSValue() {
        setManualDNSServers(presenter.getIsManualDNSServers());
        manualDNSCheck.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                presenter.onChangedManualDNSServers(manualDNSCheck.isChecked());
            }
        });
    }

    private void configureDNSList() {
        manualDNSList.setAdapter(presenter.getListAdapter());
    }

    private void configureRawMode() {
        manualDNSRawModeCheckbox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                presenter.onChangedEditModeValue(manualDNSRawModeCheckbox.isChecked(), manualDNSEditText.getText().toString());
            }
        });
    }

    private void configureShowCommentedLines() {
        showCommentedLinesCheckbox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                presenter.onChangedShowCommentedLinesCheckbox(showCommentedLinesCheckbox.isChecked());
            }
        });
    }

    private void configureRestoreDefaultsButton() {
        restoreDefaultConfigurationButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                presenter.resetDNSConfigToDefault();
            }
        });
    }

    @Override
    public void setManualDNSServers(boolean isManual) {
        manualDNSCheck.setChecked(isManual);
    }

    @Override
    public void showRawModeError(String errorMessage) {
        manualDNSEditText.setError(errorMessage);
        manualDNSRawModeCheckbox.setChecked(true);
    }

    @Override
    public void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void showToastAndCloseScreen(String message) {
        String finalMessage = "DNS servers config updated";
        if (message != null && !message.isEmpty()) {
            finalMessage = message;
        }
        Toast.makeText(this, finalMessage, Toast.LENGTH_SHORT).show();
        new Handler(getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                Intent returnIntent = new Intent();
                setResult(Activity.RESULT_OK, returnIntent);
                finish();
            }
        }, 500);
    }

    @Override
    public void resetToDefaultMode() {
        DNSServerConfigUtils.hideKeyboard(manualDNSEditText);
        manualDNSRawModeCheckbox.setChecked(false);
        manualDNSList.setVisibility(View.VISIBLE);
        manualDNSEditText.setVisibility(View.GONE);
        manualDNSEditText.setError(null);
        showCommentedLinesCheckbox.setVisibility(View.VISIBLE);
        presenter.onChangedShowCommentedLinesCheckbox(showCommentedLinesCheckbox.isChecked());
    }

    @Override
    public void showRawMode(String rawModeText) {
        if (!manualDNSRawModeCheckbox.isChecked()) {
            manualDNSRawModeCheckbox.setChecked(true);
        }
        manualDNSEditText.setText(rawModeText);
        manualDNSList.setVisibility(View.GONE);
        manualDNSEditText.setVisibility(View.VISIBLE);
        showCommentedLinesCheckbox.setVisibility(View.GONE);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        presenter.saveState(
                outState,
                manualDNSRawModeCheckbox.isChecked(),
                manualDNSEditText.getText().toString(),
                showCommentedLinesCheckbox.isChecked()
        );
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        presenter.onDestroy();
        super.onDestroy();
    }
}

interface DNSServerConfigView {
    void setManualDNSServers(boolean isManual);

    void showRawModeError(String errorMessage);

    void showToast(String message);

    void showToastAndCloseScreen(String message);

    void resetToDefaultMode();

    void showRawMode(String rawModeText);
}
