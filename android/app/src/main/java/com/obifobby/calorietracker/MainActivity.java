package com.obifobby.calorietracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.JsResult;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.window.OnBackInvokedDispatcher;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Shows the bundled index.html and supplies the few things a WebView lacks compared with Chrome. */
public class MainActivity extends Activity {
    // Saved data belongs to this address. Changing it would make existing logs disappear.
    private static final String HOST = "appassets.androidplatform.net";
    private static final String HOME = "https://" + HOST + "/index.html";
    private static final int SAVE_BACKUP = 1, OPEN_BACKUP = 2;

    private WebView web;
    private ValueCallback<Uri[]> pendingFile;
    private boolean pageLoaded;
    private Boolean pendingResult; // a backup result that arrived before the page was ready

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.ocean));
        FrameLayout root = new FrameLayout(this);
        root.addView(web);
        setContentView(root);
        keepClearOfSystemBars(root);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true); // lets the page read the backup file the user picks
        web.addJavascriptInterface(new Bridge(), "AndroidApp");
        web.setWebViewClient(new Pages());
        web.setWebChromeClient(new Dialogs());
        web.loadUrl(HOME);

        // Android 13+ delivers Back here; older versions call onBackPressed below.
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::goBack);
        }
    }

    /**
     * The backup being saved waits in a file, not in memory, so it survives Android
     * closing the app while the save dialog is open.
     */
    private File backupDraft() {
        return new File(getCacheDir(), "backup-draft.json");
    }

    /** Android 15+ draws apps behind the status bar, navigation bar and keyboard. */
    private void keepClearOfSystemBars(FrameLayout root) {
        if (Build.VERSION.SDK_INT < 35) return;
        root.setOnApplyWindowInsetsListener((v, in) -> {
            Insets i = in.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        });
    }

    /** Back closes an open sheet, then steps back through tabs, then leaves the app. */
    /** Android 8-12 only: from Android 13 the callback registered in onCreate handles Back. */
    @Override
    @SuppressWarnings("deprecation")
    @android.annotation.SuppressLint("GestureBackNavigation")
    public void onBackPressed() {
        goBack();
    }

    private void goBack() {
        web.evaluateJavascript("!!(window.closeOpenSheet && closeOpenSheet())", closed -> {
            if ("true".equals(closed)) return;
            if (web.canGoBack()) web.goBack();
            else moveTaskToBack(true);
        });
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        Uri uri = result == RESULT_OK && data != null ? data.getData() : null;
        if (request == OPEN_BACKUP && pendingFile != null) {
            pendingFile.onReceiveValue(uri == null ? null : new Uri[]{uri});
            pendingFile = null;
        } else if (request == SAVE_BACKUP) {
            File draft = backupDraft();
            if (uri == null) { // cancelled
                draft.delete();
                return;
            }
            boolean ok = false;
            if (draft.exists()) {
                try (InputStream in = new FileInputStream(draft);
                     OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                    byte[] buf = new byte[65536];
                    for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
                    ok = true;
                } catch (IOException | RuntimeException e) {
                    // reported to the page below
                }
            }
            draft.delete();
            backupDone(ok);
        }
    }

    private void backupDone(boolean ok) {
        if (!pageLoaded) { // the app was reopened: tell the page once it has loaded
            pendingResult = ok;
            return;
        }
        web.evaluateJavascript("window.backupDone && backupDone(" + ok + ")", null);
    }

    /** Called from index.html as window.AndroidApp. */
    private class Bridge {
        @JavascriptInterface
        public void saveBackup(String name, String text) {
            boolean written;
            try (OutputStream out = new FileOutputStream(backupDraft())) {
                out.write(text.getBytes(StandardCharsets.UTF_8));
                written = true;
            } catch (IOException e) {
                written = false;
            }
            boolean ready = written;
            runOnUiThread(() -> {
                if (!ready) {
                    backupDone(false);
                    return;
                }
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/json")
                        .putExtra(Intent.EXTRA_TITLE, name);
                try {
                    startActivityForResult(i, SAVE_BACKUP);
                } catch (ActivityNotFoundException e) {
                    backupDraft().delete();
                    backupDone(false);
                }
            });
        }

        @JavascriptInterface
        public void copyText(String text) {
            runOnUiThread(() -> getSystemService(ClipboardManager.class)
                    .setPrimaryClip(ClipData.newPlainText("Calorie tracker", text)));
        }
    }

    private class Pages extends WebViewClient {
        @Override
        public void onPageFinished(WebView v, String url) {
            pageLoaded = true;
            if (pendingResult != null) {
                boolean ok = pendingResult;
                pendingResult = null;
                backupDone(ok);
            }
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
            if (!HOST.equals(r.getUrl().getHost())) return null;
            if ("/index.html".equals(r.getUrl().getPath())) {
                try {
                    return new WebResourceResponse("text/html", "utf-8", getAssets().open("index.html"));
                } catch (IOException e) {
                    // fall through to 404
                }
            }
            return new WebResourceResponse("text/plain", "utf-8", 404, "Not found", null, null);
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
            if (HOST.equals(r.getUrl().getHost())) return false;
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl()));
            } catch (ActivityNotFoundException e) {
                // nothing can open it
            }
            return true;
        }
    }

    private class Dialogs extends WebChromeClient {
        @Override
        public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
            if (pendingFile != null) pendingFile.onReceiveValue(null);
            pendingFile = cb;
            // Any type: many file managers do not label .json files as JSON.
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
            try {
                startActivityForResult(i, OPEN_BACKUP);
                return true;
            } catch (ActivityNotFoundException e) {
                pendingFile = null;
                return false;
            }
        }

        @Override
        public boolean onJsConfirm(WebView v, String url, String message, JsResult result) {
            new AlertDialog.Builder(MainActivity.this)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok, (d, w) -> result.confirm())
                    .setNegativeButton(android.R.string.cancel, (d, w) -> result.cancel())
                    .setOnCancelListener(d -> result.cancel())
                    .show();
            return true;
        }
    }
}
