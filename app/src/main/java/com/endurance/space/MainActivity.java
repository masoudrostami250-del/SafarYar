package com.endurance.space;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
public class MainActivity extends Activity {
 private SpaceView space; private TextView status;
 @Override public void onCreate(Bundle b){super.onCreate(b);
  getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Color.rgb(2,5,18));
  space=new SpaceView(this);root.addView(space,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout destinations=new LinearLayout(this);destinations.setGravity(Gravity.CENTER);destinations.setBackgroundColor(Color.rgb(9,17,36));
  String[] names={"منظومه شمسی","زحل و قمرها","آندرومدا","سیاه‌چاله"};
  for(int i=0;i<names.length;i++){final int n=i;Button b1=button(names[i]);b1.setOnClickListener(v->{space.setDestination(n);status.setText("مقصد انتخاب شد: "+names[n]);});destinations.addView(b1,new LinearLayout.LayoutParams(0,-2,1));}
  root.addView(destinations);
  LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);controls.setBackgroundColor(Color.rgb(6,12,27));
  addMove(controls,"چپ",-0.7f,0,0);addMove(controls,"راست",0.7f,0,0);addMove(controls,"بالا",0,.7f,0);addMove(controls,"پایین",0,-.7f,0);addMove(controls,"جلو",0,0,-.7f);addMove(controls,"عقب",0,0,.7f);root.addView(controls);
  status=new TextView(this);status.setTextColor(Color.WHITE);status.setTextSize(12);status.setGravity(Gravity.CENTER);status.setPadding(5,5,5,7);
  status.setText("استقامت | کشیدن صفحه: چرخش دوربین | دو انگشت: زوم | دکمه‌ها: حرکت");root.addView(status);
  setContentView(root);
 }
 private Button button(String s){Button b=new Button(this);b.setText(s);b.setTextSize(10);b.setAllCaps(false);return b;}
 private void addMove(LinearLayout row,String label,float x,float y,float z){Button b=button(label);b.setOnClickListener(v->{space.move(x,y,z);status.setText("حرکت سفینه‌ها و دوربین: "+label);});row.addView(b,new LinearLayout.LayoutParams(0,-2,1));}
}
