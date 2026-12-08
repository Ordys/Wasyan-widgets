package com.wasyan.glyphlab;
import android.app.*;
import android.content.*;
import android.os.*;
import android.net.Uri;
import android.media.MediaPlayer;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
public class MainActivity extends Activity {
 private TextView selection; private MediaPlayer preview;
 private void choose(int request,String type){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType(type);i.addCategory(Intent.CATEGORY_OPENABLE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,request);}
 private void status(){if(selection!=null)selection.setText("Фото: "+(getSharedPreferences("goyda",0).contains("photo")?"выбрано":"встроенный Охлобыстин")+" · Звук: "+(getSharedPreferences("goyda",0).contains("audio")?"выбран":"встроенная запись"));}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null||(request!=501&&request!=502))return;Uri uri=data.getData();try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);getSharedPreferences("goyda",0).edit().putString(request==501?"photo":"audio",uri.toString()).apply();status();}catch(Exception e){Toast.makeText(this,"Не удалось открыть файл. Выберите локальный файл.",Toast.LENGTH_LONG).show();}}
 private void previewAudio(){String uri=getSharedPreferences("goyda",0).getString("audio",null);try{if(preview!=null)preview.release();preview=uri==null?MediaPlayer.create(this,R.raw.goyda_default):MediaPlayer.create(this,Uri.parse(uri));if(preview==null)throw new IllegalStateException();preview.start();}catch(Exception e){Toast.makeText(this,"Не удалось воспроизвести файл",Toast.LENGTH_SHORT).show();}}
 @Override protected void onDestroy(){if(preview!=null){preview.release();preview=null;}super.onDestroy();}
 public void onCreate(Bundle b){super.onCreate(b);
  ScrollView s=new ScrollView(this); LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(32,64,32,32); root.setBackgroundColor(0xff111111); s.addView(root); setContentView(s);
  text(root,"WASYAN\nGLYPH LAB",36,Color.WHITE);
  text(root,"01 / GLYPH PET\nПитомец реагирует на заряд, нагрев и встряхивание. Удержание кнопки — реакция.",18,Color.WHITE);
  text(root,"02 / GLYPH POWER\nМощность на стороне батареи в ваттах. Удержание — процент заряда.",18,Color.WHITE);
  text(root,"03 / GLYPH RADAR\nСкорость общего трафика влияет на число точек. Удержание — смена режима радара.",18,Color.WHITE);
  text(root,"04 / GLYPH DOOM\nМрачные пиксельные анимации. Удержание — следующий символ.",18,Color.WHITE);
  text(root,"05 / GLYPH GOYDA\nОхлобыстин и короткая запись встроены. Удержание кнопки воспроизводит звук. Можно заменить фото и аудио.",18,Color.WHITE);
  selection=new TextView(this);selection.setTextColor(Color.WHITE);root.addView(selection);status();
  Button photo=new Button(this);photo.setText("Выбрать портрет");root.addView(photo);photo.setOnClickListener(v->choose(501,"image/*"));
  Button audio=new Button(this);audio.setText("Выбрать аудио");root.addView(audio);audio.setOnClickListener(v->choose(502,"audio/*"));
  Button listen=new Button(this);listen.setText("Проверить звук");root.addView(listen);listen.setOnClickListener(v->previewAudio());
  text(root,"06 / GLYPH SPOTIFY\nУдержание: запуск коллекции или следующий трек. Требуется однократная настройка Spotify.",18,Color.WHITE);
  Button music=new Button(this);music.setText("Настроить Spotify");root.addView(music);music.setOnClickListener(v->startActivity(new Intent(this,SpotifySettings.class)));
  Button a=new Button(this);a.setText("Открыть Glyph Toys");root.addView(a);a.setOnClickListener(v->{try{startActivity(new Intent().setComponent(new ComponentName("com.nothing.thirdparty","com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity")));}catch(Exception e){Toast.makeText(this,"Откройте настройки → Glyph Interface → Glyph Toys",Toast.LENGTH_LONG).show();}});
  text(root,"v0.4 / Phone (3) / экспериментальная версия. Добавьте игрушки в активный список. Короткое касание переключает их.",14,0xffbbbbbb);
 }
 void text(LinearLayout r,String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,0,0,28);r.addView(t);}
}