package id.tuntas.app;
import android.app.*;
import android.content.*;
import android.os.Build;

public class Alarm extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) {
    Reminders.channel(c);
    Notification.Builder b = new Notification.Builder(c)
        .setSmallIcon(R.drawable.stat)
        .setContentTitle("Jangan lupa")
        .setContentText(i.getStringExtra("t"))
                .setAutoCancel(true)
        .setContentIntent(PendingIntent.getActivity(c, 0, new Intent(c, Main.class), 0x04000000));
    if (Reminders.sound(c)) b.setDefaults(Notification.DEFAULT_ALL).setPriority(Notification.PRIORITY_HIGH);
    if (Build.VERSION.SDK_INT >= 26) {
      try { Notification.Builder.class.getMethod("setChannelId", String.class).invoke(b, Reminders.sound(c) ? Reminders.CHANNEL : Reminders.SILENT); } catch (Exception e) {}
    }
    ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(i.getDataString(), 0, b.build());
  }
}
