package com.endurance.space;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.content.Intent;
import android.net.Uri;
import android.media.MediaPlayer;
import android.widget.*;
import java.io.IOException;

public class MainActivity extends Activity {
 private SpaceView space; private TextView status; private MediaPlayer music;
 private static final int PICK_AUDIO=71;
 @Override public void onCreate(Bundle b){super.onCreate(b);
  getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Color.rgb(2,5,18));
  space=new SpaceView(this);root.addView(space,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout destinations=new LinearLayout(this);destinations.setGravity(Gravity.CENTER);destinations.setBackgroundColor(Color.rgb(9,17,36));
  String[] names={"منظومه شمسی","زحل و قمرها","آندرومدا","سیاه‌چاله"};
  for(int i=0;i<names.length;i++){final int n=i;Button b1=button(names[i]);b1.setOnClickListener(v->{space.setDestination(n);status.setText("مقصد انتخاب شد: "+names[n]);});destinations.addView(b1,new LinearLayout.LayoutParams(0,-2,1));}
  root.addView(destinations);
  LinearLayout actions=new LinearLayout(this);actions.setGravity(Gravity.CENTER);actions.setBackgroundColor(Color.rgb(6,12,27));
  Button launch=button("پرتاب از زمین");launch.setOnClickListener(v->{space.startLaunch();status.setText("مرحله پرتاب آغاز شد؛ صعود نمایشی به مدار.");});actions.addView(launch,new LinearLayout.LayoutParams(0,-2,1));
  Button audio=button("انتخاب موسیقی");audio.setOnClickListener(v->{Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.addCategory(Intent.CATEGORY_OPENABLE);pick.setType("audio/*");startActivityForResult(pick,PICK_AUDIO);});actions.addView(audio,new LinearLayout.LayoutParams(0,-2,1));
  root.addView(actions);
  LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);controls.setBackgroundColor(Color.rgb(6,12,27));
  addMove(controls,"چپ",-.7f,0,0);addMove(controls,"راست",.7f,0,0);addMove(controls,"بالا",0,.7f,0);addMove(controls,"پایین",0,-.7f,0);addMove(controls,"جلو",0,0,-.7f);addMove(controls,"عقب",0,0,.7f);root.addView(controls);
  status=new TextView(this);status.setTextColor(Color.WHITE);status.setTextSize(12);status.setGravity(Gravity.CENTER);status.setPadding(5,5,5,7);
  status.setText("استقامت | کشیدن صفحه: چرخش دوربین | دو انگشت: زوم | دکمه‌ها: حرکت");root.addView(status);
  setContentView(root);
 }
 private Button button(String s){Button b=new Button(this);b.setText(s);b.setTextSize(10);b.setAllCaps(false);return b;}
 private void addMove(LinearLayout row,String label,float x,float y,float z){Button b=button(label);b.setOnClickListener(v->{space.move(x,y,z);status.setText("حرکت سفینه‌ها و دوربین: "+label);});row.addView(b,new LinearLayout.LayoutParams(0,-2,1));}
 @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){super.onActivityResult(requestCode,resultCode,data);if(requestCode==PICK_AUDIO&&resultCode==RESULT_OK&&data!=null){Uri uri=data.getData();try{if(music!=null){music.release();music=null;}music=new MediaPlayer();music.setDataSource(this,uri);music.setOnPreparedListener(mp->{mp.setLooping(true);mp.start();status.setText("موسیقی انتخاب‌شده از حافظه گوشی در حال پخش است.");});music.setOnErrorListener((mp,what,extra)->{status.setText("پخش این فایل موسیقی ممکن نشد.");return true;});music.prepareAsync();}catch(IOException e){status.setText("خواندن فایل موسیقی ممکن نشد.");}}}
 @Override protected void onDestroy(){if(music!=null){music.release();music=null;}super.onDestroy();}
}
