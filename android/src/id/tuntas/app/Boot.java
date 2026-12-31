package id.tuntas.app;
import android.content.*;

public class Boot extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) { Reminders.schedule(c); }
}
