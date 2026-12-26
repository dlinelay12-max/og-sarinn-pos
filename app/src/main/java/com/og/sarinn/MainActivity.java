package com.og.sarinn;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static final int REQ_BT = 1001;
    private WebView webView;
    private ThermalPrinterHelper printerHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        printerHelper = new ThermalPrinterHelper(this);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(true);

        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new OGThermalUI(), "OGThermalUI");

        requestBtPermissionsIfNeeded();
        webView.loadUrl("file:///android_asset/index.html");
    }

    private void requestBtPermissionsIfNeeded() {
        List<String> needed = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.BLUETOOTH_CONNECT);
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.BLUETOOTH_SCAN);
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.ACCESS_FINE_LOCATION);
            }
        }
        if (!needed.isEmpty()) {
            ActivityCompat.requestPermissions(this, needed.toArray(new String[0]), REQ_BT);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (printerHelper != null) {
            printerHelper.disconnect();
        }
    }

    public class OGThermalUI {
        @JavascriptInterface
        public boolean isEnabled() {
            return printerHelper != null && printerHelper.isBluetoothEnabled();
        }

        @JavascriptInterface
        public String getPairedDevices() {
            return "[" + String.join(",", printerHelper.getPairedDevicesJsonList()) + "]";
        }

        @JavascriptInterface
        public String connect(String address) {
            try {
                printerHelper.connect(address);
                return "OK";
            } catch (IOException e) {
                return "ERR:" + e.getMessage();
            }
        }

        @JavascriptInterface
        public String disconnect() {
            printerHelper.disconnect();
            return "OK";
        }

        @JavascriptInterface
        public boolean isConnected() {
            return printerHelper != null && printerHelper.isConnected();
        }

        @JavascriptInterface
        public String printText(String text) {
            try {
                printerHelper.printText(text);
                return "OK";
            } catch (IOException e) {
                return "ERR:" + e.getMessage();
            }
        }
    }
}
