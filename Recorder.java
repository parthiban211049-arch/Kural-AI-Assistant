package org.example.kural;
import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.MediaStore;
import android.net.Uri;
import android.media.MediaRecorder;
import android.media.projection.*;
import android.hardware.display.*;
import android.widget.Toast;
public class Recorder extends Service {
 static volatile boolean active;
 MediaProjection projection;VirtualDisplay display;MediaRecorder recorder;ParcelFileDescriptor file;Uri uri;
 boolean recording,finished;
 Handler handler=new Handler(Looper.getMainLooper());
 final BroadcastReceiver lock=new BroadcastReceiver(){public void onReceive(Context c,Intent i){finishVideo();}};
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){
  if(i==null||"stop".equals(i.getAction())){finishVideo();return START_NOT_STICKY;}
  if(active)return START_NOT_STICKY;
  try{
   NotificationManager nm=getSystemService(NotificationManager.class);
   nm.createNotificationChannel(new NotificationChannel("video","Screen recording",NotificationManager.IMPORTANCE_DEFAULT));
   PendingIntent end=PendingIntent.getService(this,300,new Intent(this,Recorder.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
   startForeground(84,new Notification.Builder(this,"video").setSmallIcon(android.R.drawable.presence_video_online)
    .setContentTitle("Kural is recording the screen").setContentText("Tap to stop and save • No audio").setContentIntent(end)
    .setUsesChronometer(true).setOngoing(true).addAction(android.R.drawable.ic_media_pause,"Stop recording",end).build(),
     android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
   if(getSystemService(KeyguardManager.class).isKeyguardLocked())throw new IllegalStateException();
   active=true;
   registerReceiver(lock,new IntentFilter(Intent.ACTION_SCREEN_OFF));
   Intent data=i.getParcelableExtra("permission");
   projection=getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK,data);
   projection.registerCallback(new MediaProjection.Callback(){public void onStop(){finishVideo();}},handler);
   ContentValues meta=new ContentValues();
   meta.put(MediaStore.Video.Media.DISPLAY_NAME,"Kural-"+System.currentTimeMillis()+".mp4");
   meta.put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");
   meta.put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/Kural");meta.put(MediaStore.Video.Media.IS_PENDING,1);
   uri=getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,meta);
   file=getContentResolver().openFileDescriptor(uri,"w");
   android.util.DisplayMetrics dm=new android.util.DisplayMetrics();
   getSystemService(android.view.WindowManager.class).getDefaultDisplay().getRealMetrics(dm);
   float scale=Math.min(1f,1600f/Math.max(dm.widthPixels,dm.heightPixels));
   int w=Math.max(16,(int)(dm.widthPixels*scale)/16*16),h=Math.max(16,(int)(dm.heightPixels*scale)/16*16);
   recorder=new MediaRecorder();recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
   recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
   recorder.setVideoSize(w,h);recorder.setVideoFrameRate(30);recorder.setVideoEncodingBitRate(4600000);
   recorder.setOutputFile(file.getFileDescriptor());recorder.setOnErrorListener((m,a,b)->finishVideo());recorder.prepare();
   display=projection.createVirtualDisplay("Kural video",w,h,dm.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,recorder.getSurface(),null,handler);
   if(display==null)throw new IllegalStateException();
   recorder.start();recording=true;
  }catch(Exception e){finishVideo();}
  return START_NOT_STICKY;
 }
 void finishVideo(){
  if(finished)return;finished=true;active=false;
  boolean ok=false;
  try{unregisterReceiver(lock);}catch(Exception ignored){}
  try{if(recording){recorder.stop();ok=true;}}catch(Exception ignored){}
  try{if(display!=null)display.release();}catch(Exception ignored){}
  try{if(recorder!=null)recorder.release();}catch(Exception ignored){}
  try{if(file!=null)file.close();}catch(Exception ignored){}
  try{if(projection!=null)projection.stop();}catch(Exception ignored){}
  try{if(uri!=null){
   if(ok){ContentValues values=new ContentValues();values.put(MediaStore.Video.Media.IS_PENDING,0);ok=getContentResolver().update(uri,values,null,null)>0;}
   else getContentResolver().delete(uri,null,null);
  }}catch(Exception e){ok=false;}
  Toast.makeText(this,ok?"Video saved in Movies/Kural":"Recording not saved",1).show();
  stopForeground(true);stopSelf();
 }
 public void onDestroy(){finishVideo();super.onDestroy();}
}
