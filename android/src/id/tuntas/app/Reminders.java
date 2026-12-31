package id.tuntas.app;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import org.json.*;

final class Reminders {
  static final String CHANNEL = "tugas", SILENT = "senyap";

  static boolean sound(Context c) { return prefs(c).getBoolean("sound", true); }
  static void sound(Context c, boolean on) { prefs(c).edit().putBoolean("sound", on).apply(); }

  static void channel(Context c) {
    make(c, CHANNEL, "Pengingat tugas", 4);
    make(c, SILENT, "Pengingat tanpa bunyi", 2);
  }

  private static void make(Context c, String id, String name, int importance) {
    if (Build.VERSION.SDK_INT < 26) return;
    try {
      Class<?> k = Class.forName("android.app.NotificationChannel");
      Object ch = k.getConstructor(String.class, CharSequence.class, int.class).newInstance(id, name, importance);
      NotificationManager.class.getMethod("createNotificationChannel", k).invoke(c.getSystemService(Context.NOTIFICATION_SERVICE), ch);
    } catch (Exception e) {}
  }

  private static PendingIntent pending(Context c, String id, String title) {
    Intent i = new Intent(c, Alarm.class).setData(Uri.parse("tugas:" + id)).putExtra("t", title);
    return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | 0x04000000);
  }

  private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("r", 0); }

  static synchronized void save(Context c, String json, boolean sound) {
    sound(c, sound);
    AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    try {
      JSONArray old = new JSONArray(prefs(c).getString("list", "[]"));
      for (int i = 0; i < old.length(); i++) am.cancel(pending(c, old.getJSONObject(i).getString("id"), ""));
    } catch (JSONException e) {}
    prefs(c).edit().putString("list", json).apply();
    schedule(c);
  }

  static synchronized void schedule(Context c) {
    AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    try {
      JSONArray list = new JSONArray(prefs(c).getString("list", "[]"));
      for (int i = 0; i < list.length(); i++) {
        JSONObject o = list.getJSONObject(i);
        long at = o.getLong("at");
        if (at <= System.currentTimeMillis()) continue;
        PendingIntent p = pending(c, o.getString("id"), o.getString("t"));
        try { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p); }
        catch (SecurityException e) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p); }
      }
    } catch (JSONException e) {}
  }
}
