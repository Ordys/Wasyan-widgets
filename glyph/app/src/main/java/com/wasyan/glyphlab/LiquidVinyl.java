package com.wasyan.glyphlab;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.audiofx.Visualizer;
import android.os.SystemClock;

/** Local, transient FFT analysis of the output mix; never records or uploads audio. */
final class LiquidVinyl {
 private final Context context;
 private Visualizer visualizer;
 private byte[] fft;
 private long retryAt,lastSignal,lastFrame;
 private double low,mid,high,phase,renderLow,renderMid,renderHigh;
 private boolean signal;
 LiquidVinyl(Context c){context=c;}
 private static double clamp(double x){return Math.max(0,Math.min(1,x));}
 private static double ring(double r,double k,double w){return clamp(1-Math.abs(r-k)/w);}
 private boolean open(long now){
  if(visualizer!=null)return true;
  if(now<retryAt || context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)return false;
  retryAt=now+8000;
  Visualizer v=null;
  try{
   v=new Visualizer(0);
   int[] range=Visualizer.getCaptureSizeRange();
   int size=Math.min(range[1],Math.max(range[0],1024));
   if(v.setCaptureSize(size)!=Visualizer.SUCCESS)throw new IllegalStateException("FFT size");
   v.setScalingMode(Visualizer.SCALING_MODE_NORMALIZED);
   if(v.setEnabled(true)!=Visualizer.SUCCESS)throw new IllegalStateException("FFT enable");
   visualizer=v;fft=new byte[size];lastSignal=now;return true;
  }catch(Exception e){if(v!=null)try{v.release();}catch(Exception ignored){}return false;}
 }
 private void capture(long now,boolean enabled){
  signal=false;
  if(!enabled){release();return;}
  if(!open(now))return;
  try{
   if(visualizer.getFft(fft)!=Visualizer.SUCCESS){release();retryAt=now+8000;return;}
   double hz=visualizer.getSamplingRate()/1000.0/fft.length;
   if(hz<=0){release();return;}
   double[] sum=new double[3];int[] count=new int[3];
   for(int i=1;i<fft.length/2;i++){
    double f=i*hz;if(f<30||f>10000)continue;
    int band=f<250?0:f<2500?1:2;
    double m=Math.hypot(fft[2*i],fft[2*i+1]);
    sum[band]+=m*m;count[band]++;
   }
   for(int i=0;i<3;i++)sum[i]=Math.sqrt(sum[i]/Math.max(1,count[i]));
   if(sum[0]+sum[1]+sum[2]>.5)lastSignal=now;
   signal=now-lastSignal<1800;
   if(!signal && now-lastSignal>8000){release();retryAt=now+5000;return;}
   double l=clamp(Math.log1p(sum[0])/Math.log(42)),m=clamp(Math.log1p(sum[1])/Math.log(25)),h=clamp(Math.log1p(sum[2])/Math.log(14));
   low+=(l-low)*(l>low?.65:.23);mid+=(m-mid)*(m>mid?.55:.25);high+=(h-high)*(h>high?.7:.3);
  }catch(Exception e){release();retryAt=now+8000;}
 }
 void release(){if(visualizer!=null){try{visualizer.setEnabled(false);}catch(Exception ignored){}try{visualizer.release();}catch(Exception ignored){}visualizer=null;}fft=null;signal=false;low=mid=high=0;}
 void draw(int[] pixels,boolean playing,double progress,boolean audio,float sensitivity,double flash){
  long now=SystemClock.elapsedRealtime();
  double dt=lastFrame==0?.08:Math.min(.15,(now-lastFrame)/1000.0);lastFrame=now;
  if(playing){phase+=dt;capture(now,audio);}
  else release();
  if(playing){
   renderLow=signal?clamp(low*sensitivity):.22+.16*Math.sin(phase*3.1);
   renderMid=signal?clamp(mid*sensitivity):.3+.16*Math.cos(phase*2.7);
   renderHigh=signal?clamp(high*sensitivity):.12;
  }
  double l=renderLow,m=renderMid,h=renderHigh;
  for(int y=-12;y<=12;y++)for(int x=-12;x<=12;x++){
   double r=Math.hypot(x,y);if(r>12)continue;
   double a=Math.atan2(y,x);
   double angle=(a+Math.PI/2+2*Math.PI)%(2*Math.PI)/(2*Math.PI);
   double wobble=(.3+1.55*m)*(.65*Math.sin(a*4-phase*1.8)+.35*Math.cos(a*3+phase*2.7));
   double v=0;
   for(int j=0;j<3;j++){
    double rr=3.0+j*2.05+1.15*l+wobble*(.4+j*.3);
    rr=Math.min(9.2,rr);
    double glint=Math.pow((1+Math.cos(a*2-phase*3+j*.9))/2,6);
    v=Math.max(v,ring(r,rr,.82+.24*l)*clamp(.65+.2*l+.45*h*glint));
   }
   if(r<1.6&&r>.65)v=.9;
   double p=clamp(progress);
   v=Math.max(v,ring(r,11.0,.95)*(angle<p?1:.13));
   if(progress>=0){double d=Math.abs(angle-p);d=Math.min(d,1-d);v=Math.max(v,ring(r,11,1.05)*Math.exp(-d*d*1700));}
   if(playing)v=Math.max(v,flash*ring(r,3+8*(1-flash),1.1));
   else if(Math.abs(y)<=2&&(x==-1||x==1))v=1;
   pixels[(y+12)*25+x+12]=(int)Math.round(255*clamp(v));
  }
 }
}
