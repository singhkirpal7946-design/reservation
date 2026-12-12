package com.roseva.fitness;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.content.Intent;
import android.speech.tts.TextToSpeech;
import java.util.Locale;
public class MainActivity extends Activity {
  TextToSpeech tts;
  @Override public void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    tts = new TextToSpeech(this, status -> { if(status == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("hi","IN")); });
    WebView web = new WebView(this);
    WebSettings settings = web.getSettings(); settings.setJavaScriptEnabled(true); settings.setDomStorageEnabled(true);
    web.addJavascriptInterface(new Object(){
      @JavascriptInterface public void speak(String text){ runOnUiThread(() -> { if(tts!=null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "roseva"); }); }
      @JavascriptInterface public void stopSpeak(){ runOnUiThread(() -> { if(tts!=null) tts.stop(); }); }
      @JavascriptInterface public void openPose(String exercise){ runOnUiThread(() -> { Intent i=new Intent(MainActivity.this, PoseActivity.class); i.putExtra("exercise", exercise); startActivity(i); }); }
    }, "RosevaAndroid");
    web.setWebViewClient(new WebViewClient()); setContentView(web); web.loadUrl("file:///android_asset/index.html");
  }
  @Override protected void onDestroy(){ if(tts!=null){tts.stop();tts.shutdown();} super.onDestroy(); }
}
