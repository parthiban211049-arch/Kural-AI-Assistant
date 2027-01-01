package org.example.kural;
import android.content.Context;
import android.media.*;
import java.io.*;
final class Playback {
 static void play(Context ctx,String text)throws Exception{
  ByteArrayOutputStream pcm=new ByteArrayOutputStream();
  for(String key:LocalVoice.keys(text)){
   if(Reply.clip(text)!=null&&ctx.getSharedPreferences("kural",0).getBoolean("ta",false))key="ta_"+key;
   try(InputStream stream=ctx.getAssets().open("clips/"+key+".pcm")){
    byte[] bytes=new byte[8192];int n;while((n=stream.read(bytes))>0)pcm.write(bytes,0,n);
   }
  }
  byte[] samples=pcm.toByteArray();
  AudioTrack track=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder()
   .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
   .setAudioFormat(new AudioFormat.Builder().setSampleRate(16000).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
   .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setTransferMode(AudioTrack.MODE_STATIC)
   .setBufferSizeInBytes(samples.length).build();
  try{
   if(track.write(samples,0,samples.length)!=samples.length)throw new IOException();
   track.play();
   long limit=android.os.SystemClock.elapsedRealtime()+samples.length/32+800;
   while(track.getPlaybackHeadPosition()<samples.length/2&&android.os.SystemClock.elapsedRealtime()<limit)Thread.sleep(15);
  }finally{track.release();}
 }
}
