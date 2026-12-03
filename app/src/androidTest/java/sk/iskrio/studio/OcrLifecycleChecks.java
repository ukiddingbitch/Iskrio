package sk.iskrio.studio;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import java.io.*;
import java.lang.reflect.*;
import org.json.JSONObject;
final class OcrLifecycleChecks {
 static void field(MainActivity a,String name,Object value){try{Field f=MainActivity.class.getDeclaredField(name);f.setAccessible(true);f.set(a,value);}catch(Exception e){throw new AssertionError(e);}}
 static Object field(MainActivity a,String name){try{Field f=MainActivity.class.getDeclaredField(name);f.setAccessible(true);return f.get(a);}catch(Exception e){throw new AssertionError(e);}}
 static MainActivity recreate(Instrumentation i,MainActivity a){Instrumentation.ActivityMonitor monitor=i.addMonitor(MainActivity.class.getName(),null,false);i.runOnMainSync(a::recreate);Activity next=i.waitForMonitorWithTimeout(monitor,10000);i.removeMonitor(monitor);if(!(next instanceof MainActivity))throw new AssertionError("Activity did not restart");i.waitForIdleSync();return(MainActivity)next;}
 static JSONObject run(Instrumentation i)throws Exception {
  MainActivity a=(MainActivity)i.startActivitySync(new Intent(i.getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));i.waitForIdleSync();
  File photo=File.createTempFile("lifecycle-",".png",i.getTargetContext().getCacheDir());Bitmap image=Bitmap.createBitmap(1500,1000,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(image);canvas.drawColor(Color.WHITE);Paint p=new Paint();p.setColor(Color.BLACK);p.setTextSize(60);for(int y=80;y<1000;y+=80)canvas.drawText("Offline recognition during recreation",30,y,p);try(OutputStream out=new FileOutputStream(photo)){image.compress(Bitmap.CompressFormat.PNG,100,out);}image.recycle();
  final MainActivity first=a;
  i.runOnMainSync(()->{try{field(first,"importKind","ocr");Method m=MainActivity.class.getDeclaredMethod("recognizeText",Uri.class,File.class);m.setAccessible(true);m.invoke(first,Uri.fromFile(photo),null);Bundle saved=new Bundle();first.onSaveInstanceState(saved);if(saved.getBoolean("ocrPicking"))throw new AssertionError("OCR processing was saved as an open picker");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
  a=recreate(i,a);if((Boolean)field(a,"importBusy"))throw new AssertionError("OCR restart blocks future imports");JSONObject result=new JSONObject().put("processingRestartUnblocked",true);
  final MainActivity second=a;i.runOnMainSync(()->{field(second,"importKind","ocr");field(second,"ocrPickerOpen",true);field(second,"importBusy",true);});a=recreate(i,a);if(!(Boolean)field(a,"ocrPickerOpen")||!(Boolean)field(a,"importBusy"))throw new AssertionError("Pending picker not restored");final MainActivity third=a;i.runOnMainSync(()->third.onActivityResult(41,Activity.RESULT_CANCELED,null));if((Boolean)field(a,"importBusy")||(Boolean)field(a,"ocrPickerOpen"))throw new AssertionError("Cancelled picker remains busy");result.put("pickerRestartAndCancel",true);
  File folder=new File(i.getTargetContext().getCacheDir(),"ocr-camera");folder.mkdirs();File capture=File.createTempFile("capture-",".jpg",folder);final MainActivity fourth=a;i.runOnMainSync(()->{field(fourth,"cameraPhoto",capture);field(fourth,"importBusy",true);});a=recreate(i,a);if(!capture.equals(field(a,"cameraPhoto")))throw new AssertionError("Pending camera file not restored");final MainActivity last=a;i.runOnMainSync(()->{try{Method method=MainActivity.class.getDeclaredMethod("finishTextCamera",int.class,Intent.class);method.setAccessible(true);method.invoke(last,Activity.RESULT_CANCELED,null);}catch(Exception e){throw new AssertionError(e);}});for(int wait=0;wait<100&&(Boolean)field(a,"importBusy");wait++)Thread.sleep(50);if(capture.exists()||(Boolean)field(a,"importBusy"))throw new AssertionError("Camera cancel leaked file or busy state");result.put("cameraRestartAndCancel",true);i.runOnMainSync(a::finish);photo.delete();return result;
 }
}
