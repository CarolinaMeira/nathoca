package br.nathoca.app;
import android.app.*;
import android.content.*;
import android.os.Build;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.*;
/** Lembrete diario do treino, mesmo com o app fechado. So avisa se a pessoa ainda nao treinou hoje. */
public class Avisos extends BroadcastReceiver {
  static final String TREINO = "br.nathoca.app.TREINO", CANAL = "treino";
  static final String[][] FRASES = {
    {"Acorde, Nath!", "O violão está com saudade. Os vizinhos, nem tanto."},
    {"Cinco minutinhos de violão?", "O estádio não vai lotar sozinho."},
    {"O dó está com dó de você", "Volte para tocar uma fase hoje."},
    {"Seu violão perguntou por você", "Ele disse que está acumulando pó."},
    {"Hora do show!", "A plateia já está sentada. É só o gato, mas vale."}};
  static JSONObject ler(Context c) { try { return new JSONObject(c.getSharedPreferences("avisos", 0).getString("j", "{}")); } catch (JSONException e) { return new JSONObject(); } }
  static void guardar(Context c, String j) { try { new JSONObject(j); } catch (JSONException e) { return; } c.getSharedPreferences("avisos", 0).edit().putString("j", j).commit(); agendar(c); }
  static String dia(int d) { Calendar q = Calendar.getInstance(); q.set(Calendar.HOUR_OF_DAY, 12); q.add(Calendar.DAY_OF_MONTH, d); return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(q.getTime()); }
  static boolean pode(Context c) {
    if (Build.VERSION.SDK_INT < 24) return true;
    try { return (Boolean) NotificationManager.class.getMethod("areNotificationsEnabled").invoke(c.getSystemService(Context.NOTIFICATION_SERVICE)); } catch (Exception e) { return true; }
  }
  static void agendar(Context c) { JSONObject o = ler(c); um(c, TREINO, 1, o.optBoolean("on"), o.optInt("h", 19), o.optInt("m")); }
  static void um(Context c, String acao, int n, boolean liga, int h, int m) {
    AlarmManager a = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    PendingIntent p = PendingIntent.getBroadcast(c, n, new Intent(c, Avisos.class).setAction(acao), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    if (!liga) { a.cancel(p); return; }
    Calendar q = Calendar.getInstance(); q.set(Calendar.HOUR_OF_DAY, h); q.set(Calendar.MINUTE, m); q.set(Calendar.SECOND, 0); q.set(Calendar.MILLISECOND, 0);
    if (q.getTimeInMillis() <= System.currentTimeMillis()) q.add(Calendar.DAY_OF_MONTH, 1);
    a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, q.getTimeInMillis(), p);
  }
  @Override public void onReceive(Context c, Intent i) {
    JSONObject o = ler(c); String u = o.optString("ult"); int n = o.optInt("seq");
    if (TREINO.equals(i.getAction()) && o.optBoolean("on") && !dia(0).equals(u)) {
      String[] f = FRASES[(int) (System.currentTimeMillis() / 86400000L % FRASES.length)];
      if (dia(-1).equals(u) && n > 1) mostrar(c, 1, "Sua ofensiva de " + n + " dias quer continuar", "Uma fase rápida já vale o dia."); else mostrar(c, 1, f[0], f[1]);
    }
    agendar(c);
  }
  static void mostrar(Context c, int n, String titulo, String texto) {
    if (!pode(c)) return;
    NotificationManager m = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    Notification.Builder b = new Notification.Builder(c);
    // canal exigido do Android 8 em diante; por reflexao porque compilamos com a API 23
    if (Build.VERSION.SDK_INT >= 26) try {
      Class<?> k = Class.forName("android.app.NotificationChannel");
      m.getClass().getMethod("createNotificationChannel", k).invoke(m, k.getConstructor(String.class, CharSequence.class, int.class).newInstance(CANAL, "Lembrete de treino", 3));
      Notification.Builder.class.getMethod("setChannelId", String.class).invoke(b, CANAL);
    } catch (Exception e) { return; }
    PendingIntent p = PendingIntent.getActivity(c, 0, new Intent(c, Main.class).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    m.notify(n, b.setSmallIcon(R.drawable.aviso).setColor(0xff0b6b43).setContentTitle(titulo).setContentText(texto.replace("\n", ", ")).setStyle(new Notification.BigTextStyle().bigText(texto)).setContentIntent(p).setAutoCancel(true).build());
  }
}
