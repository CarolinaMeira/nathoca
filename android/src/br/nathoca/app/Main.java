package br.nathoca.app;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;
import java.io.*;
import java.util.*;
public class Main extends Activity {
  static final String BASE = "https://appassets.androidplatform.net/";
  static final String NOVIDADES = "https://raw.githubusercontent.com/CarolinaMeira/nathoca/main/";
  static final String[] MIC = {PermissionRequest.RESOURCE_AUDIO_CAPTURE};
  WebView w; Atualizador at; volatile byte[] pagina; long ultima; volatile boolean buscando;
  ValueCallback<Uri[]> escolha; Voz voz; PermissionRequest pedido;
  void js(final String t) { runOnUiThread(new Runnable() { public void run() { w.evaluateJavascript(t, null); } }); }
  boolean temMic() { return checkSelfPermission("android.permission.RECORD_AUDIO") == android.content.pm.PackageManager.PERMISSION_GRANTED; }
  WebResourceResponse vazio() { return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", new HashMap<String,String>(), new ByteArrayInputStream(new byte[0])); }
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    int v = 0; try { v = getPackageManager().getPackageInfo(getPackageName(), 0).versionCode; } catch (Exception e) { }
    at = new Atualizador(new java.io.File(getFilesDir(), "site"), NOVIDADES + "app/", v);
    w = new WebView(this);
    w.setBackgroundColor(0xff08110d);
    WebSettings s = w.getSettings();
    s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setDatabaseEnabled(true);
    s.setAllowFileAccess(false); s.setAllowContentAccess(true);
    s.setMediaPlaybackRequiresUserGesture(false);
    getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); // as maos estao no violao
    setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
    voz = new Voz(this, new Runnable() { public void run() { js("window.falaFim&&window.falaFim()"); } });
    w.addJavascriptInterface(new Ponte(), "Celular");
    w.setWebViewClient(new WebViewClient() {
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
        String u = r.getUrl().toString();
        if (u.startsWith("blob:") || u.startsWith("data:")) return null;
        // servicos de IA que a pagina pode chamar; o resto da internet fica bloqueado
        if (u.startsWith("https://generativelanguage.googleapis.com/")) return null;
        if (!u.startsWith(BASE)) return vazio();
        String p = r.getUrl().getPath().substring(1);
        String m = p.endsWith(".html") ? "text/html" : p.endsWith(".css") ? "text/css" : p.endsWith(".jpg") ? "image/jpeg" : p.endsWith(".woff2") ? "font/woff2" : "application/octet-stream";
        byte[] n = pagina; if (p.equals("index.html") && n != null) return new WebResourceResponse(m, "utf-8", new ByteArrayInputStream(n));
        try { return new WebResourceResponse(m, m.startsWith("text") ? "utf-8" : null, getAssets().open(p)); }
        catch (IOException e) { return vazio(); }
      }
      @Override public boolean shouldOverrideUrlLoading(WebView v, String u) {
        if (u.startsWith(BASE)) return false;
        if (u.startsWith("https://")) try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); } catch (ActivityNotFoundException e) { }
        return true;
      }
    });
    w.setWebChromeClient(new WebChromeClient() {
      // so o microfone, e so para a nossa pagina
      @Override public void onPermissionRequest(PermissionRequest r) {
        if (!r.getOrigin().toString().startsWith("https://appassets.androidplatform.net") || !Arrays.equals(r.getResources(), MIC)) { r.deny(); return; }
        if (temMic()) { r.grant(MIC); return; }
        if (pedido != null) pedido.deny();
        pedido = r; requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 3);
      }
      @Override public void onPermissionRequestCanceled(PermissionRequest r) { if (r == pedido) pedido = null; }
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> c, FileChooserParams p) {
        if (escolha != null) escolha.onReceiveValue(null);
        escolha = c;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*");
        try { startActivityForResult(i, 1); } catch (ActivityNotFoundException e) { escolha = null; return false; }
        return true;
      }
    });
    setContentView(w);
    abrir();
  }
  void abrir() {
    pagina = null;
    try { java.io.File f = at.escolher(); if (f != null) pagina = Atualizador.ler(new FileInputStream(f)); } catch (IOException e) { }
    w.loadUrl(BASE + "index.html");
  }
  void procurar() {
    if (buscando || System.currentTimeMillis() - ultima < 600000) return;
    buscando = true;
    new Thread() { public void run() {
      try {
        final boolean nova = at.buscar(); ultima = System.currentTimeMillis();
        if (nova) runOnUiThread(new Runnable() { public void run() { w.evaluateJavascript("window.novaVersao&&window.novaVersao()", null); } });
      } catch (Exception e) { /* sem internet: tenta na proxima vez que abrir */ }
      buscando = false;
    } }.start();
  }
  @Override protected void onActivityResult(int q, int r, Intent d) {
    super.onActivityResult(q, r, d);
    if (q == 1 && escolha != null) {
      Uri u = r != RESULT_OK ? null : d != null ? d.getData() : null;
      escolha.onReceiveValue(u != null ? new Uri[]{u} : null); escolha = null;
    }
  }
  @Override public void onBackPressed() { if (w.canGoBack()) w.goBack(); else super.onBackPressed(); }
  @Override protected void onPause() { super.onPause(); voz.calar(); w.onPause(); }
  @Override protected void onResume() { super.onResume(); w.onResume(); permissao(); procurar(); }
  @Override public void onRequestPermissionsResult(int q, String[] p, int[] r) { super.onRequestPermissionsResult(q, p, r); if (q == 3 && pedido != null) { if (temMic()) pedido.grant(MIC); else pedido.deny(); pedido = null; } permissao(); }
  @Override protected void onDestroy() { voz.fechar(); w.destroy(); super.onDestroy(); }
  void permissao() { w.evaluateJavascript("window.permissaoAvisos&&window.permissaoAvisos()", null); }
  class Ponte {
    @JavascriptInterface public void avisos(String j) { Avisos.guardar(Main.this, j); }
    @JavascriptInterface public boolean falar(String t) { return voz.falar(t); }
    @JavascriptInterface public void calar() { voz.calar(); }
    @JavascriptInterface public boolean copiaGravar(String n, String t) { return Copia.gravar(Main.this, n, t); }
    @JavascriptInterface public String copiaLer(String n) { return Copia.ler(Main.this, n); }
    /** Pergunta ao Gemini sem passar pelo WebView. So fala com esse endereco. */
    @JavascriptInterface public void perguntarIA(final int id, final String caminho, final String chave, final String corpo) {
      new Thread() { public void run() {
        int st = 0; String t = ""; java.net.HttpURLConnection c = null;
        if (caminho.matches("models/[A-Za-z0-9.-]+:generateContent")) try {
          c = (java.net.HttpURLConnection) new java.net.URL("https://generativelanguage.googleapis.com/v1beta/" + caminho).openConnection();
          c.setConnectTimeout(10000); c.setReadTimeout(40000); c.setInstanceFollowRedirects(false); c.setRequestMethod("POST"); c.setDoOutput(true);
          c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("x-goog-api-key", chave);
          OutputStream o = c.getOutputStream(); o.write(corpo.getBytes("UTF-8")); o.close();
          int n = c.getResponseCode(); InputStream i = n < 400 ? c.getInputStream() : c.getErrorStream();
          t = i == null ? "" : new String(Atualizador.ler(i), "UTF-8"); st = n;
        } catch (Exception e) { st = 0; } finally { if (c != null) c.disconnect(); }
        final String js = "window.respostaIA&&window.respostaIA(" + id + "," + st + "," + org.json.JSONObject.quote(t).replace("\u2028", "\\u2028").replace("\u2029", "\\u2029") + ")";
        runOnUiThread(new Runnable() { public void run() { w.evaluateJavascript(js, null); } });
      } }.start();
    }
    @JavascriptInterface public boolean podeAvisar() { return Avisos.pode(Main.this); }
    @JavascriptInterface public void testarAviso() { Avisos.mostrar(Main.this, 3, "Acorde, Nath!", "É assim que o lembrete vai aparecer."); }
    @JavascriptInterface public void pedirAvisos() { runOnUiThread(new Runnable() { public void run() {
      if (android.os.Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2); else permissao(); } }); }
    @JavascriptInterface public void abrirAjustes() { runOnUiThread(new Runnable() { public void run() {
      Intent i = android.os.Build.VERSION.SDK_INT >= 26 ? new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE", getPackageName())
        : new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.parse("package:" + getPackageName()));
      try { startActivity(i); } catch (ActivityNotFoundException e) { } } }); }
    @JavascriptInterface public void pronto() { at.pronto(); }
    @JavascriptInterface public void recarregar() { runOnUiThread(new Runnable() { public void run() { abrir(); w.clearHistory(); } }); }
  }
}
