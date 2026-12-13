package com.nexos.halite;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.mozilla.geckoview.AllowOrDeny;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoRuntimeSettings;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoView;

import java.io.File;
import java.io.FileOutputStream;
import java.net.URI;

/** Home Assistant Lite for Android 5.0+: a bare, self-bundled Gecko (Firefox) view around your dashboard. */
public class MainActivity extends Activity {
    private static final String PREFS = "lite";
    private static final String KEY_URL = "url";

    private FrameLayout root;
    private static GeckoRuntime runtime;
    private GeckoSession session;
    private GeckoView geckoView;
    private boolean canGoBack;
    private String haOrigin;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(17, 17, 17));
        setContentView(root);
        String url = prefs().getString(KEY_URL, null);
        if (url == null) showSetup(null); else showWeb(url, b);
    }

    private SharedPreferences prefs() { return getSharedPreferences(PREFS, MODE_PRIVATE); }

    private static String normalize(String in) {
        String s = in == null ? "" : in.trim();
        if (s.isEmpty()) return null;
        if (!s.matches("(?i)^https?://.*")) s = "http://" + s;
        try {
            URI u = new URI(s);
            if (u.getHost() == null) return null;
            String path = u.getRawPath() == null ? "" : u.getRawPath().replaceAll("/$", "");
            return u.getScheme() + "://" + u.getRawAuthority() + path;
        } catch (Exception e) { return null; }
    }

    private static String originOf(String url) {
        try { URI u = new URI(url); return u.getScheme() + "://" + u.getRawAuthority(); }
        catch (Exception e) { return null; }
    }

    private void showSetup(String error) {
        root.removeAllViews();
        closeSession();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        col.setPadding(pad, pad, pad, pad);
        col.setGravity(Gravity.CENTER);

        final EditText input = new EditText(this);
        input.setHint("http://homeassistant.local:8123");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.GRAY);
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_GO);
        String cur = prefs().getString(KEY_URL, "");
        input.setText(cur);

        final Button go = new Button(this);
        go.setText("Open");
        final TextView err = new TextView(this);
        err.setTextColor(Color.rgb(255, 102, 102));
        if (error != null) err.setText(error);

        View.OnClickListener submit = v -> {
            String url = normalize(input.getText().toString());
            if (url == null) { err.setText("Enter a valid URL"); return; }
            prefs().edit().putString(KEY_URL, url).apply();
            showWeb(url, null);
        };
        go.setOnClickListener(submit);
        input.setOnEditorActionListener((v, a, e) -> { submit.onClick(v); return true; });

        col.addView(input, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(go);
        col.addView(err);
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void showWeb(String url, Bundle state) {
        root.removeAllViews();
        haOrigin = originOf(url);
        if (runtime == null) runtime = GeckoRuntime.create(getApplicationContext(), runtimeSettings());
        closeSession();
        session = new GeckoSession();
        canGoBack = false;
        session.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override public void onCanGoBack(GeckoSession s, boolean can) { canGoBack = can; }
            @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession s, LoadRequest r) {
                return GeckoResult.fromValue(allow(r.uri) ? AllowOrDeny.ALLOW : AllowOrDeny.DENY);
            }
            @Override public GeckoResult<GeckoSession> onNewSession(GeckoSession s, String uri) {
                allow(uri);   // popups: anything off-origin goes to the browser, HA pages stay put
                return GeckoResult.fromValue(null);
            }
        });
        session.open(runtime);
        geckoView = new GeckoView(this);
        geckoView.setSession(session);
        root.addView(geckoView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        session.loadUri(url);
    }

    /**
     * Memory tuning for 1 GB devices: one content process, no GPU process, small caches,
     * no safe-browsing / telemetry background work. Prefs go in through Gecko's YAML config file.
     */
    private GeckoRuntimeSettings runtimeSettings() {
        File cfg = new File(getFilesDir(), "gecko-config.yaml");
        String yaml = "env:\n"
            + "  MOZ_CRASHREPORTER_DISABLE: 1\n"
            + "prefs:\n"
            + "  layers.gpu-process.enabled: false\n"
            + "  dom.ipc.processCount: 1\n"
            + "  dom.ipc.processPrelaunch.enabled: false\n"
            + "  dom.ipc.keepProcessesAlive.web: 0\n"
            + "  browser.sessionhistory.max_total_viewers: 0\n"
            + "  browser.cache.memory.capacity: 8192\n"
            + "  image.mem.surfacecache.max_size_kb: 32768\n"
            + "  media.memory_cache_max_size: 8192\n"
            + "  media.memory_caches_combined_limit_kb: 16384\n"
            + "  javascript.options.mem.nursery.max_kb: 4096\n"
            + "  memory.free_dirty_pages: true\n"
            + "  browser.safebrowsing.malware.enabled: false\n"
            + "  browser.safebrowsing.phishing.enabled: false\n"
            + "  browser.safebrowsing.downloads.enabled: false\n"
            + "  browser.safebrowsing.provider.google.updateURL: ''\n"
            + "  browser.safebrowsing.provider.google4.updateURL: ''\n"
            + "  toolkit.telemetry.enabled: false\n"
            + "  datareporting.healthreport.uploadEnabled: false\n";
        try (FileOutputStream o = new FileOutputStream(cfg)) { o.write(yaml.getBytes("UTF-8")); }
        catch (Exception ignored) {}
        GeckoRuntimeSettings st = new GeckoRuntimeSettings.Builder()
            .configFilePath(cfg.getAbsolutePath())
            .extensionsProcessEnabled(false)
            .build();
        st.setWebContentIsolationStrategy(GeckoRuntimeSettings.STRATEGY_ISOLATE_NOTHING);
        return st;
    }

    private void closeSession() {
        if (geckoView != null) { geckoView.releaseSession(); geckoView = null; }
        if (session != null) { session.close(); session = null; }
    }

    /** Returns true if the engine may load it; off-origin http(s) is sent to the system browser. */
    private boolean allow(String uri) {
        if (uri == null || !uri.matches("(?i)^https?://.*")) return true;
        if (uri.equals(haOrigin) || uri.startsWith(haOrigin + "/") || uri.startsWith(haOrigin + "?")) return true;
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(uri))); } catch (Exception ignored) {}
        return false;
    }

    @Override public boolean onKeyDown(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_BACK && session != null && canGoBack) { session.goBack(); return true; }
        return super.onKeyDown(code, e);
    }

    @Override public boolean onCreateOptionsMenu(Menu m) {
        m.add(0, 1, 0, "Change server URL");
        m.add(0, 2, 1, "Reload");
        return true;
    }

    @Override public boolean onOptionsItemSelected(MenuItem i) {
        if (i.getItemId() == 1) { showSetup(null); return true; }
        if (i.getItemId() == 2 && session != null) { session.reload(); return true; }
        return super.onOptionsItemSelected(i);
    }

    // Let Gecko drop rendering/JS timers and shrink while we're in the background.
    @Override protected void onStop() { super.onStop(); if (session != null) session.setActive(false); }
    @Override protected void onStart() { super.onStart(); if (session != null) session.setActive(true); }

    @Override protected void onDestroy() { closeSession(); super.onDestroy(); }
}
