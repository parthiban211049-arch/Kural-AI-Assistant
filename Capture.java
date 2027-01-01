package org.example.kural;
import android.app.*;
import android.os.*;
import android.content.*;
import android.media.projection.*;
import android.widget.Toast;
public class Capture extends Activity {
 protected void onCreate(Bundle b){
  super.onCreate(b);if(b!=null)return;
  if(Build.VERSION.SDK_INT<29||getSystemService(KeyguardManager.class).isKeyguardLocked()||Recorder.active){finish();return;}
  try{startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(),9);}
  catch(RuntimeException e){finish();}
 }
 protected void onActivityResult(int req,int result,Intent data){
  super.onActivityResult(req,result,data);
  if(req==9&&result==RESULT_OK&&data!=null){
   try{startForegroundService(new Intent(this,Recorder.class).putExtra("permission",data));}
   catch(RuntimeException e){Toast.makeText(this,"Recording could not start",1).show();}
  }
  finish();
 }
}
