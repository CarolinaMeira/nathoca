package br.nathoca.app;
import android.content.Context;
import android.util.Base64;
import java.io.*;
import org.json.JSONArray;
/** Copia de seguranca: a unica pasta que o Android leva para a conta Google da pessoa (res/xml/copia.xml). */
class Copia {
  static final long TETO = 22L << 20; // o Android recusa copias acima de 25 MB
  static File pasta(Context c) { File d = new File(c.getFilesDir(), "copia"); d.mkdirs(); return d; }
  static File arq(Context c, String n) { return n != null && n.matches("dados\\.json") ? new File(pasta(c), n) : null; }
  static synchronized String listar(Context c) {
    JSONArray a = new JSONArray(); String[] l = pasta(c).list();
    if (l != null) for (String n : l) if (arq(c, n) != null) a.put(n);
    return a.toString();
  }
  static synchronized boolean gravar(Context c, String n, String t) {
    File f = arq(c, n); if (f == null || t == null) return false;
    try {
      byte[] b = n.endsWith(".json") ? t.getBytes("UTF-8") : Base64.decode(t, Base64.DEFAULT);
      long s = b.length; File[] l = pasta(c).listFiles(); if (l != null) for (File x : l) if (!x.equals(f)) s += x.length();
      if (s > TETO) return false;
      Atualizador.gravar(f, b); return true;
    } catch (Exception e) { return false; }
  }
  static synchronized String ler(Context c, String n) {
    File f = arq(c, n); if (f == null || !f.isFile()) return "";
    try { byte[] b = Atualizador.ler(new FileInputStream(f)); return n.endsWith(".json") ? new String(b, "UTF-8") : Base64.encodeToString(b, Base64.NO_WRAP); } catch (Exception e) { return ""; }
  }
  static synchronized void apagar(Context c, String n) { File f = arq(c, n); if (f != null) f.delete(); }
}
