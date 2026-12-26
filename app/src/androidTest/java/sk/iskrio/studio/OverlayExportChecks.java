package sk.iskrio.studio;

import android.content.Context;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import android.util.Base64;
import com.arthenica.ffmpegkit.*;
import org.json.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Real renderer regression: static/dynamic/occluded graphics and full codec decode. */
final class OverlayExportChecks {
 static JSONObject run(Context context)throws Exception {
  File input=new File(context.getCacheDir(),"overlay-source.mp4");
  if(!input.isFile())throw new AssertionError("Push the synthetic test MP4 to cache/overlay-source.mp4 first.");
  JSONObject info=StudioMedia.importMedia(context,Uri.fromFile(input),false,p->{});
  String version=context.getPackageManager().getPackageInfo(context.getPackageName(),0).versionName;
  boolean baseline=version.equals("2.9.3");JSONArray cases=new JSONArray();
  try {
   for(String kind:baseline?new String[]{"static","animated","underlay","split-range"}:new String[]{"static","animated","underlay","split-range","static-hd"}){
    JSONObject project=new JSONObject().put("w",640).put("h",360).put("bg","#203040");
    JSONObject clip=new JSONObject(info.toString()).put("id","video-1").put("trackId","track-2").put("startMs",0).put("endMs",4000).put("volume",1).put("speed",1);
    JSONArray clips=new JSONArray().put(clip);if(kind.equals("split-range")){clip.put("endMs",2000);clips.put(new JSONObject(clip.toString()).put("id","video-2").put("startMs",2000).put("endMs",4000).put("atMs",2000));}
    project.put("video",new JSONObject().put("mode","tracks").put("tracks",new JSONArray().put(new JSONObject().put("id","track-1")).put(new JSONObject().put("id","track-2")).put(new JSONObject().put("id","track-3")).put(new JSONObject().put("id","track-4")).put(new JSONObject().put("id","track-5"))).put("clips",clips));
    JSONObject text=new JSONObject().put("id","title").put("type","text").put("text","EXPORT SAMPLE").put("x",300).put("y",80).put("w",560).put("h",130).put("rotation",0).put("opacity",1).put("trackId","track-1").put("startMs",0).put("endMs",4000);
    JSONObject picture=new JSONObject().put("id","picture").put("type","image").put("x",500).put("y",250).put("w",140).put("h",110).put("rotation",0).put("opacity",1).put("trackId",kind.equals("underlay")?"track-3":"track-1").put("startMs",2000).put("endMs",3500);
    if(kind.equals("animated"))text.put("keyframes",new JSONArray().put(new JSONObject().put("timeMs",0).put("x",260).put("y",70).put("rotation",0).put("scale",1).put("opacity",.2)).put(new JSONObject().put("timeMs",4000).put("x",340).put("y",100).put("rotation",15).put("scale",.8).put("opacity",1)));
    project.put("layers",new JSONArray().put(text).put(picture));
    JSONObject request=new JSONObject().put("project",project).put("size",kind.equals("static-hd")?640:320).put("fps",30).put("format","mp4").put("layerImages",new JSONArray().put(new JSONObject().put("layer",text).put("png",png(true))).put(new JSONObject().put("layer",picture).put("png",png(false))));
    if(kind.equals("split-range"))request.put("rangeStartMs",1000).put("rangeEndMs",3000);
    List<JSONObject> events=Collections.synchronizedList(new ArrayList<>());long began=System.nanoTime();
    StudioEngine engine=new StudioEngine(context,n->{try{events.add(new JSONObject().put("percent",n).put("ms",(System.nanoTime()-began)/1000000));}catch(JSONException e){throw new AssertionError(e);}});
    ExecutorService worker=Executors.newSingleThreadExecutor();
    try{
     File output;
     try{output=worker.submit(()->engine.render(request)).get(150,TimeUnit.SECONDS);}catch(TimeoutException e){engine.cancel();throw new AssertionError("Export did not finish: "+kind,e);}
     long elapsed=(System.nanoTime()-began)/1000000,expected=kind.equals("split-range")?2000:4000;
     MediaMetadataRetriever metadata=new MediaMetadataRetriever();int compared=0;double worst=0;
     try{metadata.setDataSource(output.getAbsolutePath());long duration=Long.parseLong(metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));if(Math.abs(duration-expected)>150)throw new AssertionError("Wrong duration: "+duration);
      int[] samples=expected>3000?new int[]{400,1400,2800,3800}:new int[]{400,1400,1600};for(int ms:samples){
       Bitmap frame=metadata.getFrameAtTime(ms*1000L,MediaMetadataRetriever.OPTION_CLOSEST);if(frame==null)throw new AssertionError("Missing frame");
       File reference=new File(context.getCacheDir(),"overlay-baseline-"+kind+"-"+ms+".png");
       if(baseline)try(OutputStream out=new FileOutputStream(reference)){frame.compress(Bitmap.CompressFormat.PNG,100,out);}
       else if(reference.isFile()){Bitmap old=BitmapFactory.decodeFile(reference.getAbsolutePath());double error=mse(old,frame);worst=Math.max(worst,error);compared++;old.recycle();if(error>250)throw new AssertionError("Picture/order/animation changed: "+kind+" @ "+ms+" MSE="+error);}
       if(!baseline&&kind.startsWith("static")&&ms==1400){int white=0;for(int y=15*frame.getHeight()/360;y<150*frame.getHeight()/360;y++)for(int x=20*frame.getWidth()/640;x<580*frame.getWidth()/640;x++){int c=frame.getPixel(x,y);if(Color.red(c)>220&&Color.green(c)>220&&Color.blue(c)>220)white++;}if(white<100)throw new AssertionError("Text disappeared");}
       if(!baseline){try(OutputStream out=new FileOutputStream(new File(context.getCacheDir(),"overlay-current-"+kind+"-"+ms+".png"))){frame.compress(Bitmap.CompressFormat.PNG,100,out);}if(kind.startsWith("static")&&ms==2800){int c=frame.getPixel(450*frame.getWidth()/640,250*frame.getHeight()/360);if(Color.green(c)<150||Color.green(c)<Color.red(c)+50||Color.green(c)<Color.blue(c)+50)throw new AssertionError("Timed picture disappeared");}}
       frame.recycle();
      }
     }finally{metadata.release();}
     JSONObject decoded=decode(output);long gap=0,previous=0;int last=-1;JSONArray progress=new JSONArray();synchronized(events){for(JSONObject event:events){int n=event.getInt("percent");long at=event.getLong("ms");if(n<last&&!baseline)throw new AssertionError("Progress moved backwards");if(n>last){gap=Math.max(gap,at-previous);previous=at;last=n;}progress.put(event);}}
     if(last!=100)throw new AssertionError("Export did not complete progress");
     if(!baseline&&!kind.equals("static-hd")&&compared!=(expected>3000?4:3))throw new AssertionError("Missing baseline pictures");
     Files.copy(output.toPath(),new File(context.getCacheDir(),"overlay-"+kind+".mp4").toPath(),StandardCopyOption.REPLACE_EXISTING);
     cases.put(new JSONObject().put("kind",kind).put("elapsedMs",elapsed).put("bytes",output.length()).put("worstFrameMse",worst).put("comparedFrames",compared).put("longestProgressGapMs",gap).put("decode",decoded).put("progress",progress));
    }finally{worker.shutdownNow();engine.cleanup();}
   }
  }finally{File imported=StudioMedia.resolve(context,info.getString("src"));imported.delete();}
  JSONObject result=new JSONObject().put("version",version).put("cases",cases);if(!baseline)result.put("cancellation",cancel(context));
  Files.writeString(new File(context.getCacheDir(),"overlay-results.json").toPath(),result.toString());return result;
 }
 static JSONObject formats(Context context)throws Exception {
  JSONObject info=StudioMedia.importMedia(context,Uri.fromFile(new File(context.getCacheDir(),"overlay-source.mp4")),false,p->{});JSONArray results=new JSONArray();
  try{for(String format:new String[]{"gif","png","wav"}){
   JSONObject clip=new JSONObject(info.toString()).put("trackId","t").put("startMs",0).put("endMs",4000).put("speed",1).put("volume",1);
   JSONObject layer=new JSONObject().put("type","image").put("rotation",0).put("w",140).put("h",110).put("trackId","t").put("x",500).put("y",250).put("startMs",2000).put("endMs",3500).put("opacity",1);
   JSONObject project=new JSONObject().put("w",640).put("h",360).put("layers",new JSONArray().put(layer)).put("video",new JSONObject().put("mode","tracks").put("tracks",new JSONArray().put(new JSONObject().put("id","t"))).put("clips",new JSONArray().put(clip)));
   JSONObject request=new JSONObject().put("project",project).put("size",320).put("fps",30).put("format",format.equals("wav")?"mp4":format).put("atMs",2800).put("layerImages",new JSONArray().put(new JSONObject().put("layer",layer).put("png",png(false))));
   if(format.equals("wav"))request.put("audioOnly",true).put("audioFormat","wav");StudioEngine engine=new StudioEngine(context,n->{});
   try{File out=engine.render(request);JSONObject result=new JSONObject().put("format",format).put("bytes",out.length());if(format.equals("wav")){result.put("decode",decode(out,false));}else{
    Bitmap frame;if(format.equals("gif")){pl.droidsonroids.gif.GifDrawable gif=new pl.droidsonroids.gif.GifDrawable(out);try{gif.stop();if(Math.abs(gif.getDuration()-4000)>100||gif.getNumberOfFrames()<118)throw new AssertionError("GIF duration/frame count changed");for(int f=0;f<gif.getNumberOfFrames();f++){Bitmap decoded=gif.seekToFrameAndGet(f);decoded.recycle();}frame=gif.seekToFrameAndGet(84);result.put("frames",gif.getNumberOfFrames()).put("durationMs",gif.getDuration());}finally{gif.recycle();}}else frame=BitmapFactory.decodeFile(out.getAbsolutePath());
    if(frame==null||frame.getWidth()!=320||frame.getHeight()!=180)throw new AssertionError("Wrong graphic output size");int color=frame.getPixel(225,125);frame.recycle();if(Color.green(color)<150||Color.green(color)<Color.red(color)+50)throw new AssertionError("Graphic missing from "+format);
   }results.put(result);}finally{engine.cleanup();}
  }}finally{StudioMedia.resolve(context,info.getString("src")).delete();}return new JSONObject().put("formats",results);
 }
 static JSONObject cancel(Context context)throws Exception {
  JSONObject info=StudioMedia.importMedia(context,Uri.fromFile(new File(context.getCacheDir(),"overlay-source.mp4")),false,p->{});
  CountDownLatch began=new CountDownLatch(1);StudioEngine engine=new StudioEngine(context,n->{if(n>=5)began.countDown();});ExecutorService worker=Executors.newSingleThreadExecutor();
  try{
   JSONObject clip=new JSONObject(info.toString()).put("trackId","t").put("startMs",0).put("endMs",8000).put("speed",1).put("volume",1);
   JSONObject project=new JSONObject().put("w",640).put("h",360).put("video",new JSONObject().put("mode","tracks").put("tracks",new JSONArray().put(new JSONObject().put("id","t"))).put("clips",new JSONArray().put(clip)));
   Future<File> export=worker.submit(()->engine.render(new JSONObject().put("project",project).put("size",640).put("fps",30).put("format","mp4")));
   if(!began.await(30,TimeUnit.SECONDS))throw new AssertionError("Cancellation test did not start");Thread.sleep(300);long at=System.nanoTime();engine.cancel();
   try{export.get(15,TimeUnit.SECONDS);throw new AssertionError("Cancelled export returned a file");}catch(ExecutionException e){if(!(e.getCause() instanceof CancellationException))throw e;}
   engine.cleanup();if(engine.directory.exists())throw new AssertionError("Cancelled job retained temporary files");return new JSONObject().put("passed",true).put("cancelMs",(System.nanoTime()-at)/1000000);
  }finally{engine.cancel();worker.shutdownNow();engine.cleanup();StudioMedia.resolve(context,info.getString("src")).delete();}
 }
 static String png(boolean text){Bitmap b=Bitmap.createBitmap(text?560:140,text?130:110,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);if(text){p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(60);p.setColor(Color.BLACK);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(5);c.drawText("EXPORT SAMPLE",15,90,p);p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);c.drawText("EXPORT SAMPLE",15,90,p);}else{p.setColor(Color.rgb(36,210,90));c.drawRoundRect(0,0,140,110,15,15,p);p.setColor(Color.rgb(255,230,90));c.drawCircle(70,55,25,p);}ByteArrayOutputStream out=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.PNG,100,out);b.recycle();return Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);}
 static double mse(Bitmap a,Bitmap b){if(a.getWidth()!=b.getWidth()||a.getHeight()!=b.getHeight())return 1e9;double sum=0;for(int y=0;y<a.getHeight();y++)for(int x=0;x<a.getWidth();x++){int p=a.getPixel(x,y),q=b.getPixel(x,y);sum+=Math.pow(Color.red(p)-Color.red(q),2)+Math.pow(Color.green(p)-Color.green(q),2)+Math.pow(Color.blue(p)-Color.blue(q),2);}return sum/(a.getWidth()*(double)a.getHeight()*3);}
 static JSONObject decode(File file)throws Exception {return decode(file,true);}
 static JSONObject decode(File file,boolean expectVideo)throws Exception {return decode(file,expectVideo,true,true);}
 static JSONObject decode(File file,boolean expectVideo,boolean expectAudio)throws Exception {return decode(file,expectVideo,expectAudio,false);}
 private static JSONObject decode(File file,boolean expectVideo,boolean expectAudio,boolean requireSound)throws Exception {MediaExtractor ex=new MediaExtractor();int video=0,audio=0;long bytes=0,audioSamples=0;double audioEnergy=0;
  try{ex.setDataSource(file.getAbsolutePath());for(int track=0;track<ex.getTrackCount();track++){MediaFormat f=ex.getTrackFormat(track);String mime=f.getString(MediaFormat.KEY_MIME);if(!mime.startsWith("video/")&&!mime.startsWith("audio/"))continue;ex.selectTrack(track);ex.seekTo(0,MediaExtractor.SEEK_TO_CLOSEST_SYNC);MediaCodec codec=MediaCodec.createDecoderByType(mime);try{codec.configure(f,null,null,0);codec.start();boolean input=false,done=false;long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(45);MediaCodec.BufferInfo bi=new MediaCodec.BufferInfo();int frames=0;while(!done){if(System.nanoTime()>deadline)throw new AssertionError("Decoder timed out");if(!input){int at=codec.dequeueInputBuffer(10000);if(at>=0){ByteBuffer buffer=codec.getInputBuffer(at);int n=ex.readSampleData(buffer,0);if(n<0){codec.queueInputBuffer(at,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);input=true;}else{codec.queueInputBuffer(at,0,n,ex.getSampleTime(),0);ex.advance();}}}int at=codec.dequeueOutputBuffer(bi,10000);if(at>=0){if(bi.size>0){frames++;bytes+=bi.size;if(mime.startsWith("audio/")){ByteBuffer pcm=codec.getOutputBuffer(at).duplicate().order(ByteOrder.nativeOrder());pcm.position(bi.offset);pcm.limit(bi.offset+bi.size);while(pcm.remaining()>=2){double sample=pcm.getShort()/32768.0;audioEnergy+=sample*sample;audioSamples++;}}}done=(bi.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;codec.releaseOutputBuffer(at,false);}}if(frames==0)throw new AssertionError("No decoded output for "+mime);if(mime.startsWith("video/"))video++;else audio++;codec.stop();}finally{codec.release();ex.unselectTrack(track);}}}finally{ex.release();}if(video!=(expectVideo?1:0)||audio!=(expectAudio?1:0))throw new AssertionError("Missing video/audio");if(requireSound&&(audioSamples==0||audioEnergy/audioSamples<.00001))throw new AssertionError("Silent or missing decoded audio");return new JSONObject().put("videoStreams",video).put("audioStreams",audio).put("decodedBytes",bytes).put("audioRms",audioSamples>0?Math.sqrt(audioEnergy/audioSamples):0);}
}
