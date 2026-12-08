package com.wasyan.glyphlab;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import com.spotify.android.appremote.api.ConnectionParams;
import com.spotify.android.appremote.api.Connector;
import com.spotify.android.appremote.api.SpotifyAppRemote;
import com.spotify.protocol.types.PlayerState;
import com.spotify.protocol.client.Subscription;

final class SpotifyControl {
 static final String REDIRECT="com.wasyan.glyphlab://spotify-callback";
 private final Context context; private final SharedPreferences prefs;
 private final Handler h=new Handler(Looper.getMainLooper());
 private SpotifyAppRemote remote; private Subscription<PlayerState> sub;
 private boolean closed,connecting,started,playing; private int status; private int generation;
 private String lastError="";
 private long position,duration,sampledAt,changedAt; private float speed=1f;
 private String trackUri=""; private boolean pendingPress;
 private void accept(PlayerState p){
  if(closed||p==null)return;
  String uri=p.track==null?"":p.track.uri;
  if(!uri.equals(trackUri)){trackUri=uri;changedAt=SystemClock.elapsedRealtime();}
  duration=p.track==null?0:p.track.duration;
  position=Math.max(0,p.playbackPosition);sampledAt=SystemClock.elapsedRealtime();
  speed=p.playbackSpeed;playing=!p.isPaused&&p.track!=null;status=playing?2:0;
 }
 double progress(){if(duration<=0)return -1;long extra=playing?(long)(Math.max(0,SystemClock.elapsedRealtime()-sampledAt)*Math.max(0,speed)):0;return Math.max(0,Math.min(1,(position+extra)/(double)duration));}
 double trackFlash(){return Math.max(0,1-(SystemClock.elapsedRealtime()-changedAt)/550.0);}
 void observe(){connect(false,()->{},()->{});}
 private final Runnable refresh=new Runnable(){public void run(){
  if(closed||remote==null||!remote.isConnected())return;
  remote.getPlayerApi().getPlayerState().setResultCallback(p->{if(!closed)accept(p);});
  h.postDelayed(this,4000);
 }};
 SpotifyControl(Context c){context=c;prefs=c.getSharedPreferences("spotify",0);}
 int state(){return status;}
 String error(){return lastError;}
 private void fail(Throwable e){if(closed)return;connecting=false;pendingPress=false;status=3;lastError=e==null?"Unknown error":String.valueOf(e.getMessage());android.util.Log.w("GlyphSpotify",lastError);}
 void authorize(Runnable success,Runnable failure){connect(true,success,failure);}
 private void connect(boolean auth,Runnable success,Runnable failure){
  if(closed||connecting)return;
  String id=prefs.getString("client","").trim();
  if(!id.matches("[0-9a-fA-F]{32}")){fail(new IllegalArgumentException("Set Spotify Client ID first"));failure.run();return;}
  if(remote!=null&&remote.isConnected()){success.run();return;}
  connecting=true;status=1;int gen=++generation;
  try{
   SpotifyAppRemote.connect(context,new ConnectionParams.Builder(id).setRedirectUri(REDIRECT).showAuthView(auth).build(),new Connector.ConnectionListener(){
    @Override public void onConnected(SpotifyAppRemote value){if(closed||generation!=gen){SpotifyAppRemote.disconnect(value);return;}connecting=false;remote=value;status=0;
     sub=remote.getPlayerApi().subscribeToPlayerState();sub.setEventCallback(SpotifyControl.this::accept);sub.setErrorCallback(e->{if(!closed)fail(e);});h.removeCallbacks(refresh);h.post(refresh);success.run();if(pendingPress){pendingPress=false;press();}}
    @Override public void onFailure(Throwable e){if(!closed&&generation==gen){fail(e);failure.run();}}
   });
   h.postDelayed(()->{if(!closed&&connecting&&generation==gen){generation++;fail(new IllegalStateException("Spotify connection timed out"));failure.run();}},auth?120000:12000);
  }catch(Exception e){fail(e);failure.run();}
 }
 void press(){if(closed)return;if(connecting){pendingPress=true;return;}connect(false,()->{
   if(remote==null||!remote.isConnected())return;
   if(started&&playing){remote.getPlayerApi().skipNext().setResultCallback(x->{if(!closed){status=2;}}).setErrorCallback(this::fail);return;}
   String uri=prefs.getString("uri","").trim();
   if(uri.isEmpty()){fail(new IllegalStateException("Set Liked Songs collection URI"));return;}
   status=1;
   remote.getPlayerApi().play(uri).setResultCallback(x->{if(closed)return;started=true;playing=true;status=2;
    if(prefs.getBoolean("shuffle",false))remote.getPlayerApi().setShuffle(true).setErrorCallback(this::fail);
   }).setErrorCallback(this::fail);
  },()->{});}
 void close(){closed=true;generation++;h.removeCallbacksAndMessages(null);if(sub!=null){sub.cancel();sub=null;}if(remote!=null){SpotifyAppRemote.disconnect(remote);remote=null;}}
}
