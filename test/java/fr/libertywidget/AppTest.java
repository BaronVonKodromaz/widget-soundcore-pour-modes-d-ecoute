package fr.libertywidget;
import org.junit.Test; import org.junit.runner.RunWith; import static org.junit.Assert.*;
import org.robolectric.*; import org.robolectric.annotation.*; import org.robolectric.shadows.*;
import android.bluetooth.*; import android.content.*; import android.graphics.*; import android.view.*; import android.widget.*; import android.app.*; import android.appwidget.*;
import java.io.*;
@RunWith(RobolectricTestRunner.class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk=34)
public class AppTest {
  Application c=RuntimeEnvironment.getApplication();
  void shot(boolean wide,int mode,int busy,int wdp,int hdp,String name) throws Exception {
    float d=c.getResources().getDisplayMetrics().density; int w=(int)(wdp*d),h=(int)(hdp*d);
    FrameLayout host=new FrameLayout(c); View v=ModeWidget.views(c,wide,mode,busy).apply(c,host);
    v.measure(View.MeasureSpec.makeMeasureSpec(w,1<<30),View.MeasureSpec.makeMeasureSpec(h,1<<30)); v.layout(0,0,w,h);
    Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888); v.draw(new Canvas(b));
    try(FileOutputStream o=new FileOutputStream(System.getProperty("shots")+"/"+name+".png")){b.compress(Bitmap.CompressFormat.PNG,100,o);} }
  void all(String s) throws Exception { shot(true,0,-1,150,80,"wide_anc"+s); shot(true,1,-1,150,80,"wide_tr"+s); shot(true,0,1,150,80,"wide_busy"+s); shot(false,1,-1,72,180,"tall_tr"+s); shot(false,-1,-1,72,180,"tall_none"+s); shot(true,0,-1,130,56,"wide_small"+s);}
  @Test @Config(qualifiers="fr-rFR-notnight-xxhdpi") public void light() throws Exception { all("_l"); }
  @Test @Config(qualifiers="fr-rFR-night-xxhdpi") public void dark() throws Exception { all("_d"); }
  void idle() throws Exception { for(int i=0;i<40;i++){Thread.sleep(50); Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); if(Earbuds.busy<0) break;} Thread.sleep(100); Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); }
  @Test public void noPermissionThenNoDevice() throws Exception {
    BluetoothAdapter a=c.getSystemService(BluetoothManager.class).getAdapter(); Shadows.shadowOf(a).setEnabled(true);
    int id=Shadows.shadowOf(AppWidgetManager.getInstance(c)).createWidget(WideWidget.class,R.layout.widget_wide);
    View w=Shadows.shadowOf(AppWidgetManager.getInstance(c)).getViewFor(id);
    w.findViewById(R.id.slot_anc).performClick(); idle();
    assertTrue(ShadowToast.getTextOfLatestToast(),ShadowToast.getTextOfLatestToast().contains("autoriser"));
    Shadows.shadowOf(c).grantPermissions("android.permission.BLUETOOTH_CONNECT");
    w=Shadows.shadowOf(AppWidgetManager.getInstance(c)).getViewFor(id);
    w.findViewById(R.id.slot_tr).performClick(); idle();
    assertTrue(ShadowToast.getTextOfLatestToast(),ShadowToast.getTextOfLatestToast().contains("Aucun Liberty"));
    assertEquals(-1,Earbuds.busy); }
  @Test public void activityOpens(){ Activity a=Robolectric.buildActivity(MainActivity.class).setup().get(); assertNotNull(a); }
}
