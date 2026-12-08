package com.wasyan.glyphlab;
import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Bundle;
import android.graphics.Color;
import android.widget.*;
import java.security.MessageDigest;
import java.util.Locale;

public class SpotifySettings extends Activity {
 private CheckBox autoVinyl; private TextView autoStatus; private EditText client,collection; private CheckBox shuffle,reactive; private SeekBar sensitivity; private TextView status; private SpotifyControl control;
 private String fingerprint(){try{
  PackageInfo p=getPackageManager().getPackageInfo(getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
  byte[] hash=MessageDigest.getInstance("SHA-1").digest(p.signingInfo.getApkContentsSigners()[0].toByteArray());
  StringBuilder s=new StringBuilder();for(byte b:hash){if(s.length()>0)s.append(':');s.append(String.format(Locale.US,"%02X",b&255));}return s.toString();
 }catch(Exception e){return "Unavailable";}}
 private void text(LinearLayout l,String s,int size){TextView t=new TextView(this);t.setTextColor(Color.WHITE);t.setTextSize(size);t.setPadding(0,8,0,12);t.setText(s);l.addView(t);}
 private boolean save(){String id=client.getText().toString().trim();String uri=collection.getText().toString().trim();
  if(!id.matches("[0-9a-fA-F]{32}")){client.setError("Нужен Client ID из Spotify Dashboard");return false;}
  if(uri.startsWith("https://open.spotify.com/playlist/"))uri="spotify:playlist:"+uri.substring("https://open.spotify.com/playlist/".length()).split("[?#/]")[0];
  if(uri.startsWith("https://open.spotify.com/user/"))uri=uri.substring("https://open.spotify.com/user/".length()).split("[?#/]")[0];
  if(!uri.startsWith("spotify:")&&!uri.isEmpty())uri="spotify:user:"+uri+":collection";
  if(!uri.matches("spotify:(user:[^:]+:collection|playlist:[A-Za-z0-9]+|collection:tracks)")){collection.setError("Укажите ID профиля Spotify или URI плейлиста");return false;}
  getSharedPreferences("spotify",0).edit().putString("client",id).putString("uri",uri).putBoolean("shuffle",shuffle.isChecked()).apply();return true;
 }
 @Override public void onCreate(Bundle b){super.onCreate(b);ScrollView sc=new ScrollView(this);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(32,64,32,32);l.setBackgroundColor(0xff111111);sc.addView(l);setContentView(sc);
  SharedPreferences p=getSharedPreferences("spotify",0);
  text(l,"GLYPH SPOTIFY",30);text(l,"Один раз зарегистрируйте приложение в Spotify Dashboard (Android). Укажите пакет, SHA-1 и redirect URI ниже. Не нужен Client Secret. Затем вставьте Client ID и ID профиля Spotify (из ссылки на профиль) или ссылку на плейлист.",15);
  String config="Package: "+getPackageName()+"\nSHA-1: "+fingerprint()+"\nRedirect URI: "+SpotifyControl.REDIRECT;
  text(l,config,14);Button copy=new Button(this);copy.setText("Скопировать данные регистрации");l.addView(copy);copy.setOnClickListener(v->{((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Spotify config",config));});
  Button dashboard=new Button(this);dashboard.setText("Spotify Developer Dashboard");l.addView(dashboard);dashboard.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://developer.spotify.com/dashboard")));}catch(Exception ignored){}});
  client=new EditText(this);client.setSingleLine(true);client.setHint("Client ID");client.setText(p.getString("client",""));l.addView(client);
  collection=new EditText(this);collection.setSingleLine(true);collection.setHint("ID профиля или URI коллекции");collection.setText(p.getString("uri",""));l.addView(collection);
  shuffle=new CheckBox(this);shuffle.setTextColor(Color.WHITE);shuffle.setText("Принудительно включать обычное перемешивание");shuffle.setChecked(p.getBoolean("shuffle",false));l.addView(shuffle);
  text(l,"Для Smart Shuffle оставьте переключатель выключенным и включите Smart Shuffle в любимых треках Spotify вручную. Сохранение режима при запуске коллекции не гарантировано.",14);
  text(l,"LIQUID TIME VINYL",22);
  text(l,"Пластинка реагирует на басы, средние и высокие частоты системного аудиовыхода. Внешнее кольцо показывает прогресс трека. Если Android не предоставляет аудиосигнал, работает декоративная анимация. Микрофон не используется, звук не сохраняется и не отправляется.",14);
  reactive=new CheckBox(this);reactive.setTextColor(Color.WHITE);reactive.setText("Реакция на музыку");reactive.setChecked(p.getBoolean("audioReactive",true));l.addView(reactive);
  reactive.setOnCheckedChangeListener((v,checked)->{p.edit().putBoolean("audioReactive",checked).apply();if(checked)audioPermission();});
  Button permission=new Button(this);permission.setText("Разрешить анализ звука");l.addView(permission);permission.setOnClickListener(v->audioPermission());
  TextView gain=new TextView(this);gain.setTextColor(Color.WHITE);l.addView(gain);
  sensitivity=new SeekBar(this);sensitivity.setMax(18);sensitivity.setProgress(Math.round((p.getFloat("sensitivity",1f)-.2f)*10));l.addView(sensitivity);
  gain.setText(String.format(Locale.US,"Чувствительность: %.1f×",.2f+sensitivity.getProgress()*.1f));
  sensitivity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int value,boolean user){float f=.2f+value*.1f;gain.setText(String.format(Locale.US,"Чувствительность: %.1f×",f));if(user)p.edit().putFloat("sensitivity",f).apply();}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
  });
  text(l,"АВТОМАТИЧЕСКАЯ ВИЗУАЛИЗАЦИЯ",22);
  text(l,"Liquid Time Vinyl включается при воспроизведении Spotify, даже без выбора Glyph Toy. Для определения состояния трека нужен доступ к уведомлениям. Другие уведомления не читаются и не сохраняются.",14);
  autoVinyl=new CheckBox(this);autoVinyl.setTextColor(Color.WHITE);autoVinyl.setText("Автоматически показывать Liquid Time Vinyl");autoVinyl.setChecked(p.getBoolean("autoVinyl",false));l.addView(autoVinyl);
  autoStatus=new TextView(this);autoStatus.setTextColor(Color.WHITE);l.addView(autoStatus);
  Button access=new Button(this);access.setText("Разрешить доступ к уведомлениям");l.addView(access);
  access.setOnClickListener(v->openNotificationAccess());
  autoVinyl.setOnCheckedChangeListener((v,checked)->{
   p.edit().putBoolean("autoVinyl",checked).apply();
   if(checked&&!AutoVinylService.allowed(this)){openNotificationAccess();return;}
   syncAuto();
   if(checked&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},52);
  });
  status=new TextView(this);status.setTextColor(Color.WHITE);l.addView(status);
  Button auth=new Button(this);auth.setText("Сохранить и подключить Spotify");l.addView(auth);auth.setOnClickListener(v->{if(!save())return;if(control!=null)control.close();control=new SpotifyControl(this);status.setText("Подключение…");control.authorize(()->status.setText("Spotify подключён. Теперь активируйте Glyph Spotify."),()->status.setText("Ошибка: "+control.error()));});
  Button test=new Button(this);test.setText("Тест запуска музыки");l.addView(test);test.setOnClickListener(v->{if(!save())return;if(control==null)control=new SpotifyControl(this);control.press();status.setText("Команда отправлена. Проверьте воспроизведение.");});
 }
 private void openNotificationAccess(){try{startActivity(new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}catch(Exception e){Toast.makeText(this,"Откройте настройки доступа к уведомлениям Android",Toast.LENGTH_LONG).show();}}
 private void syncAuto(){
  if(autoVinyl==null)return;
  boolean enabled=getSharedPreferences("spotify",0).getBoolean("autoVinyl",false);
  Intent intent=new Intent(this,AutoVinylService.class);
  if(!enabled){stopService(intent);autoStatus.setText("Автозапуск выключен");return;}
  if(!AutoVinylService.allowed(this)){stopService(intent);autoStatus.setText("Требуется доступ к уведомлениям");return;}
  try{startForegroundService(intent);autoStatus.setText("Автозапуск включён. Запустите музыку в Spotify.");}
  catch(Exception e){autoStatus.setText("Не удалось запустить фоновую службу: "+e.getMessage());}
 }
 @Override protected void onResume(){super.onResume();if(autoVinyl!=null){autoVinyl.setChecked(getSharedPreferences("spotify",0).getBoolean("autoVinyl",false));syncAuto();}}
 private void audioPermission(){
  if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},51);
  else Toast.makeText(this,"Разрешение уже предоставлено",Toast.LENGTH_SHORT).show();
 }
 @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
  super.onRequestPermissionsResult(code,permissions,results);
  if(code==51)Toast.makeText(this,results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED?"Анализ звука разрешён":"Будет работать декоративная анимация",Toast.LENGTH_LONG).show();
 }
 @Override public void onDestroy(){if(control!=null)control.close();super.onDestroy();}
}
