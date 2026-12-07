package com.wasyan.widgets;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.widget.RemoteViews;
import java.util.Locale;
public class PowerWidget extends AppWidgetProvider {
 @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { for(int id:ids) render(c,m,id); }
 @Override public void onReceive(Context c, Intent i) { super.onReceive(c,i); if("com.wasyan.REFRESH".equals(i.getAction())) { int id=i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1); if(id!=-1) render(c,AppWidgetManager.getInstance(c),id); } }
 private void render(Context c,AppWidgetManager m,int id) {
 Intent b=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
 if(b==null)return;
 BatteryManager bm=(BatteryManager)c.getSystemService(Context.BATTERY_SERVICE);
 int raw=bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
 int mv=b.getIntExtra(BatteryManager.EXTRA_VOLTAGE,0);
 int t=b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
 int level=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1), scale=b.getIntExtra(BatteryManager.EXTRA_SCALE,100);
 int pct=level>=0&&scale>0?Math.round(100f*level/scale):0;
 boolean valid=raw!=Integer.MIN_VALUE&&mv>0;
 double amps=raw/1000000.0, volts=mv/1000.0;
 RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.power);
 v.setTextViewText(R.id.status, (valid?(amps>0?"CHARGING":amps<0?"DISCHARGING":"IDLE"):"POWER MONITOR")+" · TAP TO REFRESH");
 v.setTextViewText(R.id.power,valid?String.format(Locale.US,"%.1f W",Math.abs(amps*volts)):"— W");
 v.setProgressBar(R.id.level,100,pct,false);
 v.setTextViewText(R.id.details,String.format(Locale.US,"%d%%  ·  %s  ·  %.2f V  ·  %s",pct,t==Integer.MIN_VALUE?"— °C":String.format(Locale.US,"%.1f°C",t/10.0),volts,valid?String.format(Locale.US,"%.2f A",amps):"— A"));
 long ms=Build.VERSION.SDK_INT>=28?bm.computeChargeTimeRemaining():-1;
 v.setTextViewText(R.id.estimate,(ms>=0?"Full in ~"+((ms+59999)/60000)+" min · ":"")+"Battery-side power · "+new java.text.SimpleDateFormat("HH:mm",Locale.US).format(new java.util.Date()));
 Intent click=new Intent(c,PowerWidget.class).setAction("com.wasyan.REFRESH").putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
 PendingIntent p=PendingIntent.getBroadcast(c,id,click,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 for(int view:new int[]{R.id.status,R.id.power,R.id.details,R.id.estimate,R.id.level})v.setOnClickPendingIntent(view,p);
 m.updateAppWidget(id,v);
 }
}