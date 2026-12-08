package com.wasyan.glyphlab;
import android.app.Service;
import android.content.*;
import android.os.*;
import android.net.TrafficStats;
import android.hardware.*;
import android.media.*;
import android.net.Uri;
import android.graphics.*;
import com.nothing.ketchum.*;
import java.util.Random;
import java.util.Arrays;

public abstract class ToyService extends Service implements SensorEventListener {
 public static class Pet extends ToyService { protected int mode(){return 0;} }
 public static class Power extends ToyService { protected int mode(){return 1;} }
 public static class Radar extends ToyService { protected int mode(){return 2;} }
 public static class Doom extends ToyService { protected int mode(){return 3;} }
 public static class Goyda extends ToyService { protected int mode(){return 4;} }
 public static class Music extends ToyService { protected int mode(){return 5;} }
 protected abstract int mode();
 private SpotifyControl musicControl;
 private LiquidVinyl vinyl;
 private void drawMusic(){if(musicControl==null)return;int state=musicControl.state();
  if(state==3){if(vinyl!=null)vinyl.release();line(7,7,17,17,255);line(7,17,17,7,255);return;}
  if(state==1){if(vinyl!=null)vinyl.release();ring(10,45);int a=ticks%24;dot(12+(int)Math.round(10*Math.cos(a*Math.PI/12)),12+(int)Math.round(10*Math.sin(a*Math.PI/12)),255);return;}
  if(vinyl!=null){android.content.SharedPreferences prefs=getSharedPreferences("spotify",0);
   if(state==2||musicControl.progress()>=0)vinyl.draw(pixels,state==2,musicControl.progress(),prefs.getBoolean("audioReactive",true),prefs.getFloat("sensitivity",1f),musicControl.trackFlash());
   else{ring(10,80);line(10,8,10,16,220);line(10,8,16,12,220);line(16,12,10,16,220);}
  }
 }

 private MediaPlayer voice; private int[] portrait;
 private void releaseVoice(){if(voice!=null){try{voice.release();}catch(Exception ignored){}voice=null;}}
 private void playVoice(){releaseVoice();String value=getSharedPreferences("goyda",0).getString("audio",null);try{
  final MediaPlayer p=new MediaPlayer();voice=p;p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
  if(value==null){try(android.content.res.AssetFileDescriptor fd=getResources().openRawResourceFd(R.raw.goyda_default)){p.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());}}else p.setDataSource(this,Uri.parse(value));AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);if(am!=null)for(AudioDeviceInfo d:am.getDevices(AudioManager.GET_DEVICES_OUTPUTS))if(d.getType()==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER){p.setPreferredDevice(d);break;}
  p.setOnPreparedListener(m->{if(active&&voice==m){reaction=SystemClock.elapsedRealtime()+Math.max(300,m.getDuration());m.start();}});p.setOnCompletionListener(m->{if(voice==m)releaseVoice();});p.setOnErrorListener((m,w,e)->{if(voice==m)releaseVoice();return true;});p.prepareAsync();
 }catch(Exception e){releaseVoice();android.util.Log.w("GlyphLab","Audio failed",e);}}
 private void loadPortrait(){portrait=null;String value=getSharedPreferences("goyda",0).getString("photo",null);try{
  ImageDecoder.Source source=value==null?ImageDecoder.createSource(getResources(),R.drawable.goyda_default):ImageDecoder.createSource(getContentResolver(),Uri.parse(value));Bitmap b=ImageDecoder.decodeBitmap(source,(decoder,info,src)->{int w=info.getSize().getWidth(),h=info.getSize().getHeight();int side=Math.min(w,h);decoder.setTargetSize(Math.max(1,Math.round(w*64f/Math.max(w,h))),Math.max(1,Math.round(h*64f/Math.max(w,h))));decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);});
  int side=Math.min(b.getWidth(),b.getHeight());Bitmap crop=Bitmap.createBitmap(b,(b.getWidth()-side)/2,(b.getHeight()-side)/2,side,side);Bitmap small=Bitmap.createScaledBitmap(crop,25,25,true);portrait=new int[625];for(int y=0;y<25;y++)for(int x=0;x<25;x++){int c=small.getPixel(x,y);int lum=(Color.red(c)*299+Color.green(c)*587+Color.blue(c)*114)/1000;portrait[y*25+x]=Math.min(255,Math.max(0,(lum-28)*255/199));} 
 }catch(Exception e){portrait=null;android.util.Log.w("GlyphLab","Portrait failed",e);}}
 private void goyda(long now){if(portrait!=null){for(int y=0;y<25;y++)for(int x=0;x<25;x++)dot(x,y,portrait[y*25+x]);}
 else{sprite(new String[]{"000011111110000","000111111111000","001111111111100","001100000001100","001001000100100","001111101111100","001100111001100","001100010001100","001100000001100","000100111001000","000110000011000","000011111110000","000001111100000","000111111111000","011111111111110"},5,4,1,210);if(now<reaction){line(10,13,14,13,255);line(10,16,14,16,255);dot(10,14,255);dot(14,14,255);dot(10,15,255);dot(14,15,255);}}
 if(now<reaction){for(int a=0;a<360;a+=20){double z=Math.toRadians(a+ticks*8);dot(12+(int)Math.round(11*Math.cos(z)),12+(int)Math.round(11*Math.sin(z)),255);}}}

 private final Handler h=new Handler(Looper.getMainLooper());
 private final Random rng=new Random();
 private GlyphMatrixManager gm; private boolean active,ready; private int ticks,variant; private long reaction,started,traffic=-1,lastTrafficTime;
 private double rate; private SensorManager sensors; private int[] pixels=new int[625];
 private final Messenger messenger=new Messenger(new Handler(Looper.getMainLooper()){
 @Override public void handleMessage(Message msg){if(msg.what==GlyphToy.MSG_GLYPH_TOY && GlyphToy.EVENT_CHANGE.equals(msg.getData().getString(GlyphToy.MSG_GLYPH_TOY_DATA))){if(!active)return;variant++; reaction=SystemClock.elapsedRealtime()+3000;if(mode()==4)playVoice();if(mode()==5&&musicControl!=null)musicControl.press();if(ready) safeDraw();}else super.handleMessage(msg);}
 });
 private final Runnable loop=new Runnable(){public void run(){if(!active||!ready)return;safeDraw();if(active&&ready)h.postDelayed(this,mode()==1?1000:mode()==3?450:mode()==5?80:250);}};
 @Override public IBinder onBind(Intent intent){AutoVinylService.toyStarting(this);active=true;ready=false;ticks=0;variant=0;started=SystemClock.elapsedRealtime();traffic=-1;reaction=0;if(mode()==4)loadPortrait();if(mode()==5){musicControl=new SpotifyControl(this);vinyl=new LiquidVinyl(this);musicControl.observe();}
  if(mode()==0){sensors=(SensorManager)getSystemService(SENSOR_SERVICE);if(sensors!=null){Sensor a=sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);if(a!=null)sensors.registerListener(this,a,SensorManager.SENSOR_DELAY_NORMAL);}}
  gm=GlyphMatrixManager.getInstance(getApplicationContext());gm.init(new GlyphMatrixManager.Callback(){public void onServiceConnected(ComponentName n){if(!active||gm==null)return;gm.register(Glyph.DEVICE_23112);ready=true;h.removeCallbacks(loop);h.post(loop);}public void onServiceDisconnected(ComponentName n){ready=false;h.removeCallbacks(loop);if(vinyl!=null)vinyl.release();}});return messenger.getBinder();
 }
 private void stop(){if(vinyl!=null){vinyl.release();vinyl=null;}if(musicControl!=null){musicControl.close();musicControl=null;}releaseVoice();portrait=null;active=false;ready=false;h.removeCallbacks(loop);if(sensors!=null){sensors.unregisterListener(this);sensors=null;}if(gm!=null){try{gm.setMatrixFrame(new int[625]);gm.unInit();}catch(Exception ignored){}gm=null;}AutoVinylService.toyStopped(this);}
 @Override public boolean onUnbind(Intent i){stop();return false;} @Override public void onDestroy(){stop();super.onDestroy();}
 public void onAccuracyChanged(Sensor s,int a){} public void onSensorChanged(SensorEvent e){float[] v=e.values;if(v[0]*v[0]+v[1]*v[1]+v[2]*v[2]>400)reaction=SystemClock.elapsedRealtime()+2500;}
 private void dot(int x,int y,int b){if(x>=0&&x<25&&y>=0&&y<25&&(x-12)*(x-12)+(y-12)*(y-12)<=144)pixels[y*25+x]=Math.max(0,Math.min(255,b));}
 private void line(int x,int y,int X,int Y,int b){int n=Math.max(Math.abs(X-x),Math.abs(Y-y));for(int i=0;i<=n;i++)dot(x+(n==0?0:Math.round((X-x)*i/(float)n)),y+(n==0?0:Math.round((Y-y)*i/(float)n)),b);}
 private void ring(int r,int b){for(int a=0;a<360;a+=4){double z=Math.toRadians(a);dot(12+(int)Math.round(r*Math.cos(z)),12+(int)Math.round(r*Math.sin(z)),b);}}
 private void sprite(String[] s,int x,int y,int scale,int b){for(int j=0;j<s.length;j++)for(int i=0;i<s[j].length();i++)if(s[j].charAt(i)=='1')for(int dy=0;dy<scale;dy++)for(int dx=0;dx<scale;dx++)dot(x+i*scale+dx,y+j*scale+dy,b);}
 private static final String[] FONT={"111101101101111","010110010010111","111001111100111","111001111001111","101101111001001","111100111001111","111100111101111","111001010010010","111101111101111","111101111001111"};
 private void number(String s,int y){int x=(25-(s.length()*4-1))/2;for(char c:s.toCharArray()){String f=c>='0'&&c<='9'?FONT[c-'0']:c=='W'?"101101101111101":c=='-'?"000000111000000":c=='%'?"101001010100101":"000000000000000";for(int i=0;i<15;i++)if(f.charAt(i)=='1')dot(x+i%3,y+i/3,255);x+=4;}}
 private Intent battery(){return registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));}
 private void safeDraw(){try{draw();}catch(Exception e){android.util.Log.w("GlyphLab","Frame failed",e);}}
 private void draw() throws GlyphException {Arrays.fill(pixels,0);ticks++;long now=SystemClock.elapsedRealtime();switch(mode()){case 0:pet(now);break;case 1:power();break;case 2:radar(now);break;case 3:doom();break;case 4:goyda(now);break;case 5:drawMusic();break;}gm.setMatrixFrame(pixels);}
 private void pet(long now){Intent b=battery();int level=b==null?100:b.getIntExtra(BatteryManager.EXTRA_LEVEL,100);int temp=b==null?0:b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0);boolean charging=b!=null&&b.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;
  boolean surprised=now<reaction, sleepy=now-started>45000, blink=ticks%20==0||sleepy;
  ring(10,55);line(5,6,7,3,200);line(17,3,19,6,200);
  for(int x:new int[]{7,15}){if(blink&&!surprised)line(x,10,x+2,10,200);else{for(int j=0;j<3;j++)for(int i=0;i<3;i++)dot(x+i,8+j,255);if(temp>=420)line(x,7,x+2,8,255);}}
  if(surprised){line(11,14,13,14,255);line(11,17,13,17,255);dot(11,15,255);dot(13,15,255);dot(11,16,255);dot(13,16,255);}
  else if(temp>=420||level<=15){line(9,17,11,15,255);line(11,15,13,15,255);line(13,15,15,17,255);}
  else {line(8,14,10,16,255);line(10,16,14,16,255);line(14,16,16,14,255);}
  if(charging){dot(12,20,255);dot(11,21,255);dot(12,21,255);dot(13,21,255);dot(12,22,255);} }
 private void power(){Intent b=battery();BatteryManager bm=(BatteryManager)getSystemService(BATTERY_SERVICE);int ua=bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);int mv=b==null?0:b.getIntExtra(BatteryManager.EXTRA_VOLTAGE,0);int level=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);int scale=b==null?100:b.getIntExtra(BatteryManager.EXTRA_SCALE,100);boolean ok=ua!=Integer.MIN_VALUE&&mv>0;int pct=level>=0&&scale>0?Math.round(100f*level/scale):-1;
  ring(11,50);if(variant%2==1){number(pct<0?"--":pct+"%",10);return;}int watts=ok?(int)Math.min(999,Math.round(Math.abs(ua/1000000.0*mv/1000.0))):0;number(ok?watts+"W":"--W",10);
  if(ok){int dir=ua>=0?-1:1;line(12,17,12,17+dir*3,170);line(10,17+dir,12,17+dir*3,170);line(14,17+dir,12,17+dir*3,170);} }
 private void radar(long now){long rx=TrafficStats.getTotalRxBytes(),tx=TrafficStats.getTotalTxBytes();long total=rx<0||tx<0?-1:rx+tx;if(total>=0&&traffic>=0&&now>lastTrafficTime&&total>=traffic)rate=(total-traffic)*1000.0/(now-lastTrafficTime);else rate=0;traffic=total;lastTrafficTime=now;ring(5,45);ring(10,75);double a=ticks*(variant%2==0?0.27:-0.27);line(12,12,12+(int)Math.round(Math.cos(a)*10),12+(int)Math.round(Math.sin(a)*10),220);int count=rate>0?Math.min(16,1+(int)Math.log10(1+rate)*2):0;Random r=new Random(ticks/4);for(int i=0;i<count;i++){int x=3+r.nextInt(19),y=3+r.nextInt(19);dot(x,y,175);}}
 private void doom(){int scene=(ticks/12+variant)%4;switch(scene){case 0:sprite(new String[]{"00111111100","01111111110","11000000011","11011011011","11011011011","11000100011","01110001110","00111111100","00101010100"},2,4,2,205);break;case 1:line(3,12,9,7,200);line(9,7,15,7,200);line(15,7,21,12,200);line(21,12,15,17,200);line(15,17,9,17,200);line(9,17,3,12,200);int x=10+(ticks/2)%5;for(int j=10;j<=14;j++)line(x,j,x+1,j,255);break;case 2:ring(10,120);line(12,3,4,18,200);line(4,18,20,18,200);line(20,18,12,3,200);line(12,8,12,15,255);dot(12,17,255);break;default:for(int i=0;i<45;i++)dot(rng.nextInt(25),rng.nextInt(25),80+rng.nextInt(80));break;}}
}
