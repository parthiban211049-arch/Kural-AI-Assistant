package org.example.kural;
import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
public class Probe extends Activity {
 public void onCreate(Bundle b){
  super.onCreate(b);
  TextView sample=new TextView(this);sample.setText("Kural • Checking app launch");sample.setGravity(17);setContentView(sample);
  sample.postDelayed(()->{if(!isFinishing()){setResult(RESULT_OK);finish();}},450);
 }
}
