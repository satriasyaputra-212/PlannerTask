package id.tuntas.app;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.widget.FrameLayout;
import android.view.View;
import android.view.WindowInsets;
import android.content.SharedPreferences;
import android.widget.Toast;
import java.io.OutputStream;

public class Main extends Activity {
  private static final String HOME = "https://satriasyaputra-212.github.io/PlannerTask/";
  private FrameLayout root;
  private SharedPreferences moved() { return getSharedPreferences("pindah", 0); }
  private WebView web;
  private ValueCallback<Uri[]> picker;
  private String backup;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.addJavascriptInterface(new Bridge(), "Android");
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
        if (url.startsWith(HOME) || url.startsWith("file:///android_asset/")) return false;
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception e) {}
        return true;
      }
      @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
        if (!r.isForMainFrame()) return;
        v.loadDataWithBaseURL(null, "<meta name=viewport content='width=device-width'><body style='font:18px sans-serif;text-align:center;padding:60px 24px'>Butuh internet untuk membuka pertama kali.<p><a href='" + HOME + "'>Coba lagi</a>", "text/html", "utf-8", null);
      }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (picker != null) picker.onReceiveValue(null);
        picker = cb;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
        startActivityForResult(i, 1);
        return true;
      }
    });
    root = new FrameLayout(this);
    root.setBackgroundColor(0xff6c5ce7);
    root.addView(web);
    root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
      public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
        v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(), in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
        return in.consumeSystemWindowInsets();
      }
    });
    setContentView(root);
    getWindow().getDecorView().setSystemUiVisibility(0);
    web.loadUrl("file:///android_asset/index.html");
    Reminders.channel(this);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 3);
  }

  @Override public void onBackPressed() {
    web.evaluateJavascript("back()", new ValueCallback<String>() {
      public void onReceiveValue(String handled) { if (!"true".equals(handled)) finish(); }
    });
  }

  @Override protected void onActivityResult(int code, int result, Intent data) {
    Uri uri = result == RESULT_OK && data != null ? data.getData() : null;
    if (code == 1 && picker != null) {
      picker.onReceiveValue(uri == null ? null : new Uri[]{uri});
      picker = null;
    }
    if (code == 2 && uri != null) {
      try (OutputStream o = getContentResolver().openOutputStream(uri)) {
        o.write(backup.getBytes("UTF-8"));
        Toast.makeText(this, "Cadangan tersimpan", Toast.LENGTH_SHORT).show();
      } catch (Exception e) {
        Toast.makeText(this, "Gagal menyimpan cadangan", Toast.LENGTH_LONG).show();
      }
    }
  }

  class Bridge {
    @JavascriptInterface public void stash(String json) {
      moved().edit().putString("data", json).putBoolean("ok", true).apply();
      runOnUiThread(new Runnable() { public void run() { web.loadUrl(HOME); } });
    }
    @JavascriptInterface public String old() { return moved().getString("data", null); }
    @JavascriptInterface public void oldDone() { moved().edit().remove("data").apply(); }
    @JavascriptInterface public void sync(String json, boolean sound) { Reminders.save(Main.this, json, sound); }
    @JavascriptInterface public void test(boolean sound) {
      Reminders.sound(Main.this, sound);
      new Alarm().onReceive(Main.this, new Intent(Main.this, Alarm.class).setData(Uri.parse("tugas:tes")).putExtra("t", "Pengingat sudah aktif"));
    }
    @JavascriptInterface public void permission() {
      startActivity(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.parse("package:" + getPackageName())));
    }
    @JavascriptInterface public void bar(final String color) {
      runOnUiThread(new Runnable() { public void run() { int c = android.graphics.Color.parseColor(color); getWindow().setStatusBarColor(c); root.setBackgroundColor(c); } });
    }
    @JavascriptInterface public void backup(String json, String name) {
      backup = json;
      startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
          .addCategory(Intent.CATEGORY_OPENABLE).setType("application/json")
          .putExtra(Intent.EXTRA_TITLE, name), 2);
    }
  }
}
