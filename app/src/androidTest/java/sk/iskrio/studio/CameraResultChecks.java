package sk.iskrio.studio;
import android.app.*;import android.content.*;import android.graphics.*;import android.net.Uri;
import java.io.*;import java.lang.reflect.*;import java.nio.file.Files;import org.json.JSONObject;

/** Inject alternate full-photo return conventions while exercising the real activity callback. */
final class CameraResultChecks {
 static void finish(MainActivity a,int code,Intent data)throws Exception{Method m=MainActivity.class.getDeclaredMethod("finishTextCamera",int.class,Intent.class);m.setAccessible(true);m.invoke(a,code,data);}
 static void waitIdle(MainActivity a)throws Exception{for(int n=0;n<600&&(Boolean)OcrLifecycleChecks.field(a,"importBusy");n++)Thread.sleep(100);if((Boolean)OcrLifecycleChecks.field(a,"importBusy"))throw new AssertionError("Camera result remained busy");}
 static JSONObject run(Instrumentation i)throws Exception {
  Context context=i.getTargetContext();File folder=new File(context.getCacheDir(),"ocr-camera");folder.mkdirs();File source=File.createTempFile("capture-",".jpg",folder),output=File.createTempFile("capture-",".jpg",folder);
  Bitmap image=Bitmap.createBitmap(640,480,Bitmap.Config.ARGB_8888);image.eraseColor(Color.WHITE);Canvas c=new Canvas(image);Paint p=new Paint();p.setColor(Color.BLACK);p.setTextSize(32);c.drawText("Camera result 12345",30,100,p);try(OutputStream out=new FileOutputStream(source)){image.compress(Bitmap.CompressFormat.JPEG,95,out);}image.recycle();
  Uri uri=androidx.core.content.FileProvider.getUriForFile(context,context.getPackageName()+".ocr.files",source);
  Intent returned=new Intent().setData(uri);if(!CameraPhotoResult.recover(context,output,CameraPhotoResult.returnedUri(returned),()->false)||!java.util.Arrays.equals(Files.readAllBytes(source.toPath()),Files.readAllBytes(output.toPath())))throw new AssertionError("Returned full photo was lost");
  Intent clip=new Intent();clip.setClipData(ClipData.newRawUri("Photo",uri));if(!uri.equals(CameraPhotoResult.returnedUri(clip)))throw new AssertionError("ClipData photo ignored");
  if(CameraPhotoResult.returnedUri(new Intent().setData(Uri.parse("https://example.com/image.jpg")))!=null)throw new AssertionError("Remote camera URI accepted");
  MainActivity a=(MainActivity)i.startActivitySync(new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));i.waitForIdleSync();final MainActivity first=a;
  i.runOnMainSync(()->{try{OcrLifecycleChecks.field(first,"cameraPhoto",output);finish(first,Activity.RESULT_CANCELED,null);}catch(Exception e){throw new AssertionError(e);}});
  for(int n=0;n<100&&!(Boolean)OcrLifecycleChecks.field(a,"cameraReviewPending");n++)Thread.sleep(50);
  if(!(Boolean)OcrLifecycleChecks.field(a,"cameraReviewPending")||!output.isFile())throw new AssertionError("Cancelled-status photo silently lost");
  a=OcrLifecycleChecks.recreate(i,a);if(!(Boolean)OcrLifecycleChecks.field(a,"cameraReviewPending"))throw new AssertionError("Photo review lost on recreation");final MainActivity review=a;
  i.runOnMainSync(()->((AlertDialog)OcrLifecycleChecks.field(review,"cameraReview")).getButton(AlertDialog.BUTTON_NEGATIVE).performClick());
  waitIdle(a);
  if(output.exists()||(Boolean)OcrLifecycleChecks.field(a,"importBusy"))throw new AssertionError("Discard ignored");
  File recovered=File.createTempFile("capture-",".jpg",folder);final MainActivity confirmed=a;
  i.runOnMainSync(()->{try{OcrLifecycleChecks.field(confirmed,"cameraPhoto",recovered);finish(confirmed,Activity.RESULT_OK,returned);}catch(Exception e){throw new AssertionError(e);}});waitIdle(a);
  if(recovered.exists())throw new AssertionError("Confirmed camera photo not cleaned after OCR");
  java.util.concurrent.CountDownLatch shown=new java.util.concurrent.CountDownLatch(1);java.util.concurrent.atomic.AtomicReference<String> recognized=new java.util.concurrent.atomic.AtomicReference<>();final MainActivity read=a;
  i.runOnMainSync(()->((android.webkit.WebView)OcrLifecycleChecks.field(read,"web")).evaluateJavascript("document.querySelector('#ocr-text')?.value||''",value->{recognized.set(value);shown.countDown();}));
  if(!shown.await(10,java.util.concurrent.TimeUnit.SECONDS)||recognized.get()==null||!recognized.get().contains("Camera result 12345"))throw new AssertionError("Confirmed photo did not reach OCR: "+recognized.get());
  File early=File.createTempFile("capture-",".jpg",folder);final MainActivity waiting=a;
  i.runOnMainSync(()->{try{OcrLifecycleChecks.field(waiting,"cameraPhoto",early);OcrLifecycleChecks.field(waiting,"cameraExternalPending",true);OcrLifecycleChecks.field(waiting,"importBusy",true);finish(waiting,Activity.RESULT_CANCELED,null);}catch(Exception e){throw new AssertionError(e);}});
  Thread.sleep(250);if(!early.exists()||!(Boolean)OcrLifecycleChecks.field(a,"cameraResultPending"))throw new AssertionError("Early cancellation destroyed an active camera output");
  Files.copy(source.toPath(),early.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
  i.runOnMainSync(()->{try{finish(waiting,Activity.RESULT_OK,null);Method resume=MainActivity.class.getDeclaredMethod("resumeCameraResult");resume.setAccessible(true);resume.invoke(waiting);}catch(Exception e){throw new AssertionError(e);}});waitIdle(a);if(early.exists())throw new AssertionError("Deferred confirmed photo was not processed");
  File empty=File.createTempFile("capture-",".jpg",folder);final MainActivity cancel=a;
  i.runOnMainSync(()->{try{OcrLifecycleChecks.field(cancel,"cameraPhoto",empty);finish(cancel,Activity.RESULT_CANCELED,null);}catch(Exception e){throw new AssertionError(e);}});waitIdle(a);
  if(empty.exists())throw new AssertionError("True cancellation leaked a file");i.runOnMainSync(a::finish);source.delete();
  return new JSONObject().put("fullPhotoUriRecoveredExactly",true).put("clipDataAccepted",true).put("remoteUriRejected",true).put("cancelledStatusPhotoReview",true).put("reviewRestored",true).put("discardHonored",true).put("confirmedUriProcessedAndCleaned",true).put("earlyCancelDeferredUntilCameraReturns",true).put("emptyCancelHonored",true);
 }
}
