package br.nathoca.app;
import android.content.Context;
import android.speech.tts.*;
import java.util.*;
/** Voz do professor, com o leitor de texto do proprio celular. */
class Voz extends UtteranceProgressListener implements TextToSpeech.OnInitListener {
  final TextToSpeech t; final Runnable fim; volatile boolean pronta;
  Voz(Context c, Runnable fim) { this.fim = fim; t = new TextToSpeech(c, this); }
  @Override public void onInit(int s) {
    if (s != TextToSpeech.SUCCESS) return;
    try { int r = t.setLanguage(new Locale("pt", "BR")); if (r < 0) return; t.setSpeechRate(1.02f); t.setOnUtteranceProgressListener(this); pronta = true; } catch (Exception e) { }
  }
  boolean falar(String s) { try { return pronta && s != null && t.speak(s.length() > 1500 ? s.substring(0, 1500) : s, TextToSpeech.QUEUE_FLUSH, null, "n") == TextToSpeech.SUCCESS; } catch (Exception e) { return false; } }
  void calar() { try { t.stop(); } catch (Exception e) { } }
  void fechar() { try { t.shutdown(); } catch (Exception e) { } }
  @Override public void onStart(String i) { }
  @Override public void onDone(String i) { fim.run(); }
  @Override public void onError(String i) { fim.run(); }
}
