package br.nathoca.app;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
/** Busca versao.txt ("numero sha256") e baixa o index.html novo. Sem dependencias do Android, para poder ser testado no computador. */
public class Atualizador {
  final File pasta; final String base; final int embutida;
  public Atualizador(File pasta, String base, int embutida) { this.pasta = pasta; this.base = base; this.embutida = embutida; pasta.mkdirs(); }
  File f(String n) { return new File(pasta, n); }
  static byte[] ler(InputStream i) throws IOException { try { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int n; while ((n = i.read(b)) > 0) { o.write(b, 0, n); if (o.size() > 8000000) throw new IOException("grande demais"); } return o.toByteArray(); } finally { i.close(); } }
  static void gravar(File a, byte[] b) throws IOException { File t = new File(a.getPath() + ".tmp"); FileOutputStream o = new FileOutputStream(t); try { o.write(b); o.getFD().sync(); } finally { o.close(); } if (!t.renameTo(a)) throw new IOException("gravar"); }
  int numero(String n) { try { return Integer.parseInt(new String(ler(new FileInputStream(f(n))), "UTF-8").trim()); } catch (Exception e) { return 0; } }
  static String sha(byte[] b) throws Exception { StringBuilder s = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", x & 255)); return s.toString(); }
  byte[] baixar(String n) throws IOException { HttpURLConnection c = (HttpURLConnection) new URL(base + n).openConnection(); c.setConnectTimeout(10000); c.setReadTimeout(20000); c.setUseCaches(false); try { if (c.getResponseCode() != 200) throw new IOException("http " + c.getResponseCode()); return ler(c.getInputStream()); } finally { c.disconnect(); } }
  int baixada() { return numero("versao"); }
  /** Pagina a mostrar, ou null para usar a que veio no aplicativo. Se a baixada nao abriu bem duas vezes seguidas, descarta. */
  public synchronized File escolher() throws IOException {
    int v = baixada(); if (v <= embutida || !f("v" + v + ".html").exists()) return null;
    int t = numero("tentando"), falhas = t / 10 == v ? t % 10 : 0;
    if (falhas >= 2) { gravar(f("ruim"), ("" + v).getBytes("UTF-8")); f("versao").delete(); f("tentando").delete(); f("v" + v + ".html").delete(); return null; }
    gravar(f("tentando"), ("" + (v * 10 + falhas + 1)).getBytes("UTF-8")); return f("v" + v + ".html");
  }
  public synchronized void pronto() { f("tentando").delete(); }
  /** true se baixou uma versao mais nova. */
  public synchronized boolean buscar() throws Exception {
    String[] p = new String(baixar("versao.txt"), "UTF-8").trim().split("\\s+"); int v = Integer.parseInt(p[0]);
    if (v <= Math.max(embutida, baixada()) || v == numero("ruim")) return false;
    byte[] b = baixar("index.html"); if (!sha(b).equals(p[1])) throw new IOException("arquivo incompleto");
    int antes = baixada(); gravar(f("v" + v + ".html"), b); gravar(f("versao"), ("" + v).getBytes("UTF-8")); f("tentando").delete(); if (antes > 0) f("v" + antes + ".html").delete(); return true;
  }
}
