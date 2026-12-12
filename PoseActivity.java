package com.roseva.fitness;

import android.Manifest;
import androidx.activity.ComponentActivity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Canvas;
import android.view.View;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.core.ImageProxy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.pose.Pose;
import com.google.mlkit.vision.pose.PoseDetection;
import com.google.mlkit.vision.pose.PoseDetector;
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions;
import com.google.mlkit.vision.pose.PoseLandmark;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PoseActivity extends ComponentActivity {
  private PreviewView previewView; private TextView feedback, exerciseTitle; private ExecutorService cameraExecutor;
  private PoseDetector detector; private static final int REQUEST_CAMERA=42; private CameraSelector selector=CameraSelector.DEFAULT_BACK_CAMERA;
  private String exercise="Squat"; private SkeletonOverlay overlay; private long lastFeedback=0; private int reps=0; private boolean inLowerPhase=false; private TextView repCounter;
  @Override public void onCreate(Bundle b){ super.onCreate(b); getWindow().setStatusBarColor(Color.BLACK); cameraExecutor=Executors.newSingleThreadExecutor();
    if(getIntent()!=null && getIntent().hasExtra("exercise")) exercise=getIntent().getStringExtra("exercise");
    PoseDetectorOptions options=new PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build(); detector=PoseDetection.getClient(options);
    LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Color.rgb(9,9,9));
    TextView title=new TextView(this); title.setText("ROSEVA • LIVE FORM CHECK"); title.setTextColor(Color.WHITE); title.setTextSize(18); title.setPadding(18,16,18,8); root.addView(title);
    exerciseTitle=new TextView(this); exerciseTitle.setText("एक्सरसाइज: "+exercise+"  •  कैमरा साइड से रखें"); exerciseTitle.setTextColor(Color.rgb(255,100,105)); exerciseTitle.setPadding(18,0,18,10); root.addView(exerciseTitle);
    FrameLayout cameraFrame=new FrameLayout(this); previewView=new PreviewView(this); previewView.setScaleType(PreviewView.ScaleType.FILL_CENTER); cameraFrame.addView(previewView,new FrameLayout.LayoutParams(-1,-1)); overlay=new SkeletonOverlay(); cameraFrame.addView(overlay,new FrameLayout.LayoutParams(-1,-1)); root.addView(cameraFrame,new LinearLayout.LayoutParams(-1,0,1));
    repCounter=new TextView(this); repCounter.setText("रेप्स: 0"); repCounter.setTextColor(Color.rgb(255,90,95)); repCounter.setTextSize(20); repCounter.setPadding(18,10,18,0); root.addView(repCounter);
    feedback=new TextView(this); feedback.setText("कैमरा शुरू हो रहा है…"); feedback.setTextColor(Color.WHITE); feedback.setTextSize(16); feedback.setPadding(18,12,18,12); root.addView(feedback);
    TextView note=new TextView(this); note.setText("पूरा शरीर फ्रेम में रखें। Squat/Push-up/Plank के लिए साइड व्यू बेहतर है। यह अनुमान है, मेडिकल या चोट-सुरक्षा प्रमाण नहीं।"); note.setTextColor(Color.LTGRAY); note.setTextSize(12); note.setPadding(18,0,18,8); root.addView(note);
    Button flip=new Button(this); flip.setText("कैमरा बदलें (आगे/पीछे)"); flip.setOnClickListener(v->{selector=(selector==CameraSelector.DEFAULT_BACK_CAMERA)?CameraSelector.DEFAULT_FRONT_CAMERA:CameraSelector.DEFAULT_BACK_CAMERA;startCamera();}); root.addView(flip);
    Button close=new Button(this); close.setText("बंद करें"); close.setOnClickListener(v->finish()); root.addView(close); setContentView(root);
    if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED) startCamera(); else ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.CAMERA},REQUEST_CAMERA);
  }
  @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){ super.onRequestPermissionsResult(requestCode,permissions,results); if(requestCode==REQUEST_CAMERA && results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED) startCamera(); else feedback.setText("कैमरा अनुमति नहीं मिली। Android Settings में अनुमति दें।"); }
  private void startCamera(){ ListenableFuture<ProcessCameraProvider> future=ProcessCameraProvider.getInstance(this); future.addListener(()->{ try { ProcessCameraProvider provider=future.get(); Preview preview=new Preview.Builder().build(); preview.setSurfaceProvider(previewView.getSurfaceProvider()); ImageAnalysis analysis=new ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build(); analysis.setAnalyzer(cameraExecutor,this::analyze); provider.unbindAll(); provider.bindToLifecycle(this,selector,preview,analysis); }catch(Exception e){ feedback.setText("कैमरा शुरू नहीं हुआ। अनुमति और कैमरा उपलब्धता जाँचें।"); } },ContextCompat.getMainExecutor(this)); }
  private void analyze(ImageProxy proxy){ android.media.Image media=proxy.getImage(); if(media==null){proxy.close();return;} InputImage image=InputImage.fromMediaImage(media,proxy.getImageInfo().getRotationDegrees()); detector.process(image).addOnSuccessListener(pose->{overlay.setPose(pose,image.getWidth(),image.getHeight());showFeedback(pose);}).addOnFailureListener(e->runOnUiThread(()->feedback.setText("पोज़ पहचान नहीं हो सकी। रोशनी/कैमरा एंगल बदलें।"))).addOnCompleteListener(t->proxy.close()); }
  private PoseLandmark lm(Pose p,int type){ PoseLandmark a=p.getPoseLandmark(type); if(a!=null&&a.getInFrameLikelihood()>.55f)return a; return null; }
  private float angle(PoseLandmark a,PoseLandmark b,PoseLandmark c){ double abx=a.getPosition().x-b.getPosition().x, aby=a.getPosition().y-b.getPosition().y, cbx=c.getPosition().x-b.getPosition().x, cby=c.getPosition().y-b.getPosition().y; double dot=abx*cbx+aby*cby; double den=Math.sqrt((abx*abx+aby*aby)*(cbx*cbx+cby*cby)); return (float)Math.toDegrees(Math.acos(Math.max(-1,Math.min(1,dot/Math.max(1e-6,den))))); }
  private void showFeedback(Pose p){
    int sh=PoseLandmark.LEFT_SHOULDER, hip=PoseLandmark.LEFT_HIP, knee=PoseLandmark.LEFT_KNEE, ankle=PoseLandmark.LEFT_ANKLE, elbow=PoseLandmark.LEFT_ELBOW, wrist=PoseLandmark.LEFT_WRIST;
    // Prefer whichever side is more confidently visible; this reduces failures when the user turns sideways.
    int[] ss={PoseLandmark.LEFT_SHOULDER,PoseLandmark.LEFT_HIP,PoseLandmark.LEFT_KNEE,PoseLandmark.LEFT_ANKLE,PoseLandmark.LEFT_ELBOW,PoseLandmark.LEFT_WRIST};
    int[] rs={PoseLandmark.RIGHT_SHOULDER,PoseLandmark.RIGHT_HIP,PoseLandmark.RIGHT_KNEE,PoseLandmark.RIGHT_ANKLE,PoseLandmark.RIGHT_ELBOW,PoseLandmark.RIGHT_WRIST};
    float l=confidence(p,ss), r=confidence(p,rs); int[] ids=r>l?rs:ss; sh=ids[0];hip=ids[1];knee=ids[2];ankle=ids[3];elbow=ids[4];wrist=ids[5];
    PoseLandmark S=lm(p,sh), H=lm(p,hip), K=lm(p,knee), A=lm(p,ankle), E=lm(p,elbow), W=lm(p,wrist);
    if(S==null||H==null){setMsg("शरीर कैमरे में पूरा नहीं दिख रहा। पीछे हटें और कंधा-कूल्हा दिखाएँ।");return;}
    String msg="फॉर्म के मुख्य पॉइंट ट्रैक हो रहे हैं। धीरे और नियंत्रित गति करें।";
    if(exercise.toLowerCase().contains("squat")||exercise.toLowerCase().contains("lunge")){
      if(K==null||A==null){msg="घुटना और टखना कैमरे में लाएँ; साइड व्यू रखें।";} else {float a=angle(H,K,A); updateReps(a,110,155); if(a<65)msg="घुटना बहुत ज्यादा मुड़ा दिख रहा है—आरामदायक गहराई तक ही जाएँ।"; else if(a>165)msg="स्क्वाट की नीचे वाली पोज़िशन अभी स्पष्ट नहीं; नियंत्रित होकर नीचे जाएँ।"; else msg="घुटने का कोण ट्रैक हो रहा है। घुटना पैर की दिशा में रखें; यह केवल अनुमान है।";}
    } else if(exercise.toLowerCase().contains("push")||exercise.toLowerCase().contains("plank")){
      if(K==null||A==null||E==null||W==null)msg="कंधा, कोहनी, कलाई, कूल्हा और टखना दिखाएँ; साइड व्यू रखें।";
      else {float line=angle(S,H,A); if(exercise.toLowerCase().contains("push")) updateReps(angle(S,E,W),100,155); if(line<155)msg="कमर/कूल्हे नीचे या ऊपर हो सकते हैं—सिर से एड़ी तक सीधी लाइन बनाने की कोशिश करें।"; else if(exercise.toLowerCase().contains("push")&&angle(S,E,W)>175)msg="कोहनी बहुत लॉक दिख रही है—नीचे जाते समय नियंत्रित मोड़ रखें।"; else msg="शरीर की लाइन ठीक दिख रही है। कोहनी और कंधे पर नियंत्रण रखें।";}
    } else if(exercise.toLowerCase().contains("curl")){
      if(E==null||W==null)msg="कोहनी और कलाई कैमरे में दिखाएँ; साइड से खड़े हों।"; else {float a=angle(S,E,W); updateReps(a,55,145); if(Math.abs(E.getPosition().x-H.getPosition().x)>Math.abs(S.getPosition().x-H.getPosition().x)+45)msg="कोहनी आगे-पीछे हिल रही है—इसे शरीर के पास स्थिर रखें।"; else if(a<35)msg="हाथ ऊपर की ओर मुड़ा है; धीरे-धीरे नीचे लौटाएँ, झटका न दें।"; else msg="कोहनी ट्रैक हो रही है। शरीर को झुलाए बिना कर्ल करें।";}
    } else if(exercise.toLowerCase().contains("shoulder press")){
      if(E==null||W==null)msg="दोनों हाथ और कंधे कैमरे में दिखाएँ।"; else if(W.getPosition().y>S.getPosition().y+20){if(inLowerPhase){reps++;inLowerPhase=false;runOnUiThread(()->repCounter.setText("रेप्स: "+reps));}msg="हाथ अभी कंधे से ऊपर नहीं है; ऊपर प्रेस करते समय कमर पीछे न मोड़ें।";} else {inLowerPhase=true;msg="हाथ ऊपर ट्रैक हो रहा है। पेट हल्का कसें और कमर न मोड़ें।";}
    } else {msg="कंधा और कूल्हा ट्रैक हो रहे हैं। इस एक्सरसाइज के लिए विशेष नियम अभी उपलब्ध नहीं; सामान्य संकेत ही मानें।";}
    setMsg(msg+"\n\nयह AI अनुमान है, पक्का सही/गलत प्रमाण नहीं। दर्द या चक्कर हो तो रुकें।");
  }
  private void updateReps(float metric,float downThreshold,float upThreshold){ if(metric<downThreshold) inLowerPhase=true; else if(inLowerPhase && metric>upThreshold){ reps++; inLowerPhase=false; runOnUiThread(()->repCounter.setText("रेप्स: "+reps)); } }
  private float confidence(Pose p,int[] ids){float sum=0;int n=0;for(int id:ids){PoseLandmark x=p.getPoseLandmark(id);if(x!=null){sum+=x.getInFrameLikelihood();n++;}}return n==0?0:sum/n;}
  private void setMsg(String s){long now=System.currentTimeMillis();if(now-lastFeedback<350)return;lastFeedback=now;runOnUiThread(()->feedback.setText(s));}
  private class SkeletonOverlay extends View { Paint paint=new Paint(3); Pose pose; int iw=1,ih=1; SkeletonOverlay(){super(PoseActivity.this);paint.setColor(Color.rgb(255,65,75));paint.setStrokeWidth(7);paint.setStyle(Paint.Style.STROKE);}
    void setPose(Pose p,int w,int h){pose=p;iw=w;ih=h;postInvalidate();}
    @Override protected void onDraw(Canvas c){super.onDraw(c);if(pose==null)return;float sx=getWidth()/(float)ih, sy=getHeight()/(float)iw;int[][] links={{11,13},{13,15},{12,14},{14,16},{11,23},{12,24},{23,24},{23,25},{25,27},{24,26},{26,28}};paint.setColor(Color.rgb(255,65,75));for(int[] pair:links){PoseLandmark a=pose.getPoseLandmark(pair[0]),b=pose.getPoseLandmark(pair[1]);if(a!=null&&b!=null)c.drawLine(a.getPosition().y*sx,a.getPosition().x*sy,b.getPosition().y*sx,b.getPosition().x*sy,paint);}paint.setStyle(Paint.Style.FILL);for(PoseLandmark x:pose.getAllPoseLandmarks())c.drawCircle(x.getPosition().y*sx,x.getPosition().x*sy,5,paint);paint.setStyle(Paint.Style.STROKE);}
  }
  @Override protected void onDestroy(){ if(detector!=null)detector.close(); if(cameraExecutor!=null)cameraExecutor.shutdown(); super.onDestroy(); }
}
