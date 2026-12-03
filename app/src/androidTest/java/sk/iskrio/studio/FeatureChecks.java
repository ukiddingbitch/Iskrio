package sk.iskrio.studio;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import org.json.*;
import java.io.*;
final class FeatureChecks {
 static JSONObject run(Context context,String feature,String url)throws Exception {
  JSONObject report=new JSONObject();
  if(feature.equals("ocr")){
   Bitmap b=Bitmap.createBitmap(1500,650,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(Color.WHITE);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(Color.BLACK);p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));p.setTextSize(60);
   c.drawText("Hello from Iskrio",70,110,p);c.drawText("Offline text recognition 12345",70,210,p);c.drawText("Dobrý deň, krásny svet.",70,310,p);c.drawText("Život, šťastie, ľudia a čokoláda.",70,410,p);
   File f=new File(context.getCacheDir(),"ocr-test.png");try(OutputStream out=new FileOutputStream(f)){b.compress(Bitmap.CompressFormat.PNG,100,out);}b.recycle();
   OcrEngine engine=new OcrEngine();OcrEngine.Result recognized=engine.recognizeImage(context,Uri.fromFile(f),image->{});String text=recognized.text;
   if(!recognized.image.startsWith("data:image/jpeg;base64,"))throw new AssertionError("Missing photo preview");byte[] preview=android.util.Base64.decode(recognized.image.substring(recognized.image.indexOf(',')+1),android.util.Base64.DEFAULT);if(preview.length>700*1024)throw new AssertionError("Photo preview is too large");Bitmap shown=BitmapFactory.decodeByteArray(preview,0,preview.length);if(shown==null||shown.getWidth()!=1500||shown.getHeight()!=650)throw new AssertionError("Wrong photo preview");shown.recycle();report.put("photoPreview",true);report.put("text",text);if(!text.contains("Hello from Iskrio")||!text.contains("12345")||!text.contains("Dobrý deň")||!text.contains("čokoláda"))throw new AssertionError("Recognition mismatch: "+text);
   b=Bitmap.createBitmap(800,600,Bitmap.Config.ARGB_8888);b.eraseColor(Color.WHITE);try(OutputStream out=new FileOutputStream(f)){b.compress(Bitmap.CompressFormat.PNG,100,out);}b.recycle();engine.reset();String empty=engine.recognize(context,Uri.fromFile(f));if(!empty.isBlank())throw new AssertionError("Blank image returned text: "+empty);report.put("blank",true);
   engine.cancel();try{engine.recognize(context,Uri.fromFile(f));throw new AssertionError("Cancel ignored");}catch(java.util.concurrent.CancellationException expected){report.put("cancel",true);}engine.reset();
   try{java.nio.file.Files.write(f.toPath(),new byte[]{1,2,3});OcrEngine.decode(f);throw new AssertionError("Bad image accepted");}catch(IOException expected){report.put("badImage",true);}f.delete();
   report.put("cameraPermission",context.checkSelfPermission(android.Manifest.permission.CAMERA)==android.content.pm.PackageManager.PERMISSION_GRANTED);
  }else if(feature.equals("youtube-probe")){
   try(YouTubeExtractor extractor=new YouTubeExtractor()){JSONObject info=extractor.extract(context,url,false,()->true);JSONArray formats=info.optJSONArray("requested_formats");report.put("duration",info.optDouble("duration")).put("formats",formats==null?1:formats.length()).put("title",info.optString("title")).put("estimatedBytes",info.optLong("filesize",info.optLong("filesize_approx",0)));}
  }else if(feature.equals("youtube-cancel")){
   java.util.concurrent.atomic.AtomicBoolean gate=new java.util.concurrent.atomic.AtomicBoolean(true);LinkImporter task=new LinkImporter(gate::get);
   java.util.concurrent.ScheduledExecutorService timer=java.util.concurrent.Executors.newSingleThreadScheduledExecutor();long start=System.nanoTime();
   timer.schedule(()->{gate.set(false);task.cancel();task.close();},2,java.util.concurrent.TimeUnit.SECONDS);
   try{task.downloadYouTube(context,"https://youtu.be/jNQXAC9IVRw",false,n->{},task::close);throw new AssertionError("Cancellation ignored");}catch(java.util.concurrent.CancellationException expected){long elapsed=(System.nanoTime()-start)/1000000;if(elapsed>6000)throw new AssertionError("Cancellation was slow: "+elapsed);if(task.connectionCount()!=0)throw new AssertionError("Connections remained open");report.put("cancelMs",elapsed).put("connections",0);}finally{timer.shutdownNow();task.close();}
  }else if(feature.equals("link")||feature.equals("youtube-audio")){
   try(LinkImporter task=new LinkImporter(()->true)){
    JSONObject resolved=task.resolve(url,"");report.put("resolved",resolved);JSONArray items=resolved.getJSONArray("items");if(items.length()==0)throw new AssertionError("No media");String selected=items.getJSONObject(0).getString("url");File f=YouTubeUrl.host(SafeUrlPolicy.parse(selected))?task.downloadYouTube(context,selected,feature.equals("youtube-audio"),n->{},task::close):task.download(context,selected,n->{});report.put("bytes",f.length()).put("mime",LinkImporter.mediaType(f));if(LinkImporter.mediaType(f).startsWith("video/")){android.media.MediaMetadataRetriever metadata=new android.media.MediaMetadataRetriever();try{metadata.setDataSource(f.getAbsolutePath());report.put("durationMs",metadata.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION));}finally{metadata.release();}}
    if(feature.equals("youtube-audio")){android.media.MediaExtractor e=new android.media.MediaExtractor();try{e.setDataSource(f.getAbsolutePath());int audio=0,video=0;for(int i=0;i<e.getTrackCount();i++){String mime=e.getTrackFormat(i).getString("mime");if(mime.startsWith("audio/"))audio++;if(mime.startsWith("video/"))video++;}if(audio!=1||video!=0)throw new AssertionError("Audio-only download has video tracks");report.put("audioTracks",audio).put("videoTracks",video);}finally{e.release();}}if(feature.equals("link"))java.nio.file.Files.copy(f.toPath(),new File(context.getCacheDir(),"verified-download.media").toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);f.delete();task.close();if(task.connectionCount()!=0)throw new AssertionError("Open connections");
   }
  }else throw new IllegalArgumentException("Unknown feature");
  return report;
 }
}
