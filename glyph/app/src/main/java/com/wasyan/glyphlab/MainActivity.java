package com.wasyan.glyphlab;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
public class MainActivity extends Activity {
 public void onCreate(Bundle b){super.onCreate(b);
  ScrollView s=new ScrollView(this); LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(32,64,32,32); root.setBackgroundColor(0xff111111); s.addView(root); setContentView(s);
  text(root,"WASYAN\nGLYPH LAB",36,Color.WHITE);
  text(root,"01 / GLYPH PET\nПитомец реагирует на заряд, нагрев и встряхивание. Удержание кнопки — реакция.",18,Color.WHITE);
  text(root,"02 / GLYPH POWER\nМощность на стороне батареи в ваттах. Удержание — процент заряда.",18,Color.WHITE);
  text(root,"03 / GLYPH RADAR\nСкорость общего трафика влияет на число точек. Удержание — смена режима радара.",18,Color.WHITE);
  text(root,"04 / GLYPH DOOM\nМрачные пиксельные анимации. Удержание — следующий символ.",18,Color.WHITE);
  Button a=new Button(this);a.setText("Открыть Glyph Toys");root.addView(a);a.setOnClickListener(v->{try{startActivity(new Intent().setComponent(new ComponentName("com.nothing.thirdparty","com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity")));}catch(Exception e){Toast.makeText(this,"Откройте настройки → Glyph Interface → Glyph Toys",Toast.LENGTH_LONG).show();}});
  text(root,"v0.1 / Phone (3) / экспериментальная версия. Добавьте игрушки в активный список. Короткое касание переключает их.",14,0xffbbbbbb);
 }
 void text(LinearLayout r,String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,0,0,28);r.addView(t);}
}