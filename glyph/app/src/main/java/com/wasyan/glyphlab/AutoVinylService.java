package com.wasyan.glyphlab;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.media.MediaMetadata;
import android.media.session.*;
import android.os.*;
import com.nothing.ketchum.*;
import java.util.*;

public final class AutoVinylService extends Service {
 private static AutoVinylService instance;
 private static final Set<ToyService> toys=Collections.newSetFromMap(new IdentityHashMap<>());
 private static final String CHANNEL="glyph_spotify_auto";
 private final Handler h=new Handler(Looper.getMainLooper());
 private final int[] pixels=new int[625];
 private SharedPreferences prefs;
 private MediaSessionManager sessions;
 private ComponentName listener;
 private MediaController controller;
 private LiquidVinyl vinyl;
 private GlyphMatrixManager gm;
 private boolean ready,shown,running;
 private int connectionGeneration;
 private PowerManager.WakeLock wake;
 private long wakeRenew;
 private long retryAt,nextScan,pausedAt,changedAt,duration;
 private String track="";
 private PlaybackState playback;
 private static final String STOP="com.wasyan.glyphlab.STOP_AUTO";
 static boolean allowed(Context c){
  NotificationManager n=c.getSystemService(NotificationManager.class);
  return n!=null&&n.isNotificationListenerAccessGranted(new ComponentName(c,SpotifySessionAccess.class));
 }
 static void toyStarting(ToyService toy){toys.add(toy);if(instance!=null)instance.releaseMatrix();}
 static void toyStopped(ToyService toy){toys.remove(toy);if(instance!=null&&toys.isEmpty()){instance.retryAt=0;instance.nextScan=0;}}
 private final Runnable tick=new Runnable(){public void run(){
  if(!running)return;
  try{step();}catch(Exception e){android.util.Log.w("AutoVinyl","Frame error",e);releaseMatrix();retryAt=SystemClock.elapsedRealtime()+3000;}
  if(running)h.postDelayed(this,ready&&shown?80:500);
 }};
 @Override public void onCreate(){super.onCreate();instance=this;
  prefs=getSharedPreferences("spotify",0);sessions=getSystemService(MediaSessionManager.class);
  listener=new ComponentName(this,SpotifySessionAccess.class);vinyl=new LiquidVinyl(this);
 }
 @Override public int onStartCommand(Intent intent,int flags,int id){
  if(intent!=null&&STOP.equals(intent.getAction())){prefs.edit().putBoolean("autoVinyl",false).apply();stopSelf();return START_NOT_STICKY;}
  if(!prefs.getBoolean("autoVinyl",false)||!allowed(this)){stopSelf();return START_NOT_STICKY;}
  try{
   NotificationManager n=getSystemService(NotificationManager.class);
   n.createNotificationChannel(new NotificationChannel(CHANNEL,"Glyph Spotify",NotificationManager.IMPORTANCE_LOW));
   PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,SpotifySettings.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
   PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,AutoVinylService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
   Notification notification=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_media_play)
    .setContentTitle("Glyph Spotify").setContentText("Автоматический Liquid Time Vinyl")
    .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
    .addAction(new Notification.Action.Builder(null,"Выключить",stop).build()).build();
   startForeground(61,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
  }catch(Exception e){android.util.Log.w("AutoVinyl","Foreground service failed",e);stopSelf();return START_NOT_STICKY;}
  running=true;h.removeCallbacks(tick);h.post(tick);return START_STICKY;
 }
 private void scan(long now){
  nextScan=now+800;MediaController selected=null;
  try{if(sessions!=null)for(MediaController c:sessions.getActiveSessions(listener)){
   if(!"com.spotify.music".equals(c.getPackageName()))continue;
   if(selected==null)selected=c;
   PlaybackState p=c.getPlaybackState();if(p!=null&&p.getState()==PlaybackState.STATE_PLAYING){selected=c;break;}
  }}catch(SecurityException e){selected=null;}
  controller=selected;
  if(controller==null){playback=null;duration=0;track="";return;}
  playback=controller.getPlaybackState();MediaMetadata m=controller.getMetadata();
  duration=m==null?0:m.getLong(MediaMetadata.METADATA_KEY_DURATION);
  String key=m==null?"":m.getString(MediaMetadata.METADATA_KEY_MEDIA_ID);
  if(key==null||key.isEmpty())key=m==null?"":String.valueOf(m.getString(MediaMetadata.METADATA_KEY_TITLE))+"|"+m.getString(MediaMetadata.METADATA_KEY_ARTIST)+"|"+duration;
  if(!Objects.equals(key,track)){track=key;changedAt=now;}
 }
 private void step() throws GlyphException {
  long now=SystemClock.elapsedRealtime();
  if(!prefs.getBoolean("autoVinyl",false)||!allowed(this)){stopSelf();return;}
  if(!toys.isEmpty()){releaseMatrix();return;}
  if(now>=nextScan)scan(now);
  boolean playing=playback!=null&&playback.getState()==PlaybackState.STATE_PLAYING;
  if(playing)pausedAt=0;else if(pausedAt==0)pausedAt=now;
  if(!playing&&(!shown||now-pausedAt>=1800)){releaseMatrix();return;}
  if(gm==null){if(now>=retryAt&&playing)connect(now);return;}
  if(!ready){if(now>=retryAt){releaseMatrix();retryAt=now+2000;}return;}
  double progress=-1;
  if(duration>0&&playback!=null&&playback.getPosition()>=0){
   long pos=playback.getPosition();
   long updated=playback.getLastPositionUpdateTime();
   if(playing&&updated>0)pos+=(long)(Math.max(0,now-updated)*Math.max(0,playback.getPlaybackSpeed()));
   progress=Math.max(0,Math.min(1,pos/(double)duration));
  }
  Arrays.fill(pixels,0);
  vinyl.draw(pixels,playing,progress,prefs.getBoolean("audioReactive",true),prefs.getFloat("sensitivity",1f),Math.max(0,1-(now-changedAt)/550.0));
  gm.setAppMatrixFrame(pixels);shown=true;
  if(playing&&now>=wakeRenew){try{if(wake==null){PowerManager pm=getSystemService(PowerManager.class);wake=pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"GlyphLab:AutoVinyl");wake.setReferenceCounted(false);}wake.acquire(600000L);wakeRenew=now+300000L;}catch(Exception ignored){wakeRenew=now+30000L;}}
 }
 private void connect(long now){
  retryAt=now+6000;ready=false;final int generation=++connectionGeneration;
  final GlyphMatrixManager candidate=GlyphMatrixManager.getInstance(getApplicationContext());gm=candidate;
  candidate.init(new GlyphMatrixManager.Callback(){
   public void onServiceConnected(ComponentName n){h.post(()->{if(!running||gm!=candidate||generation!=connectionGeneration||!toys.isEmpty())return;try{candidate.register(Glyph.DEVICE_23112);ready=true;}catch(Exception e){releaseMatrix();}});}
   public void onServiceDisconnected(ComponentName n){h.post(()->{if(gm==candidate&&generation==connectionGeneration){releaseMatrix();retryAt=SystemClock.elapsedRealtime()+2000;}});}
  });
 }
 private void releaseMatrix(){
  connectionGeneration++;if(wake!=null&&wake.isHeld())wake.release();wakeRenew=0;
  if(vinyl!=null)vinyl.release();ready=false;
  GlyphMatrixManager old=gm;gm=null;
  if(old!=null){try{if(shown)old.closeAppMatrix();}catch(Exception ignored){}try{old.unInit();}catch(Exception ignored){}}
  shown=false;
 }
 @Override public IBinder onBind(Intent intent){return null;}
 @Override public void onDestroy(){running=false;h.removeCallbacksAndMessages(null);releaseMatrix();if(instance==this)instance=null;super.onDestroy();}
}
