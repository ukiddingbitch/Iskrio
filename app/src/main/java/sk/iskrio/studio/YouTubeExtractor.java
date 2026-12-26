package sk.iskrio.studio;

import android.content.Context;
import com.yausername.youtubedl_android.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

/** Existing bundled yt-dlp runtime: metadata only, restricted separately for YouTube and public X. */
final class YouTubeExtractor implements AutoCloseable {
 static final String VERSION="2026.12.12";
 private static final Object INITIALIZE_LOCK=new Object();
 private final String processId="iskrio-"+UUID.randomUUID();
 private volatile boolean closed,timedOut;private volatile ExtractorProxy proxy;
 void initialize(Context context)throws Exception {
  synchronized(INITIALIZE_LOCK){
   YoutubeDL.getInstance().init(context);
   File dir=new File(context.getNoBackupFilesDir(),"youtubedl-android/yt-dlp"),script=new File(dir,"yt-dlp"),stamp=new File(dir,"iskrio-version");
   String version=context.getPackageManager().getPackageInfo(context.getPackageName(),0).versionName+":"+VERSION;
   if(!script.isFile()||script.length()==0||!stamp.isFile()||!java.nio.file.Files.readString(stamp.toPath()).equals(version)){
    File temp=new File(dir,"yt-dlp.tmp");try(InputStream in=context.getResources().openRawResource(sk.iskrio.studio.R.raw.ytdlp);OutputStream out=new FileOutputStream(temp)){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}if(!temp.renameTo(script)){temp.delete();throw new IOException("Could not prepare the media extractor.");}java.nio.file.Files.writeString(stamp.toPath(),version);
   }
  }
 }
 JSONObject extract(Context context,String source,boolean audioOnly,BooleanSupplier allowed)throws Exception {return run(context,YouTubeUrl.canonical(source),audioOnly,allowed,false);}
 JSONObject extractX(Context context,String source,BooleanSupplier allowed)throws Exception {return run(context,XMedia.canonical(SafeUrlPolicy.parse(source)),false,allowed,true);}
 static String format(boolean audioOnly){return audioOnly?"bestaudio[ext=m4a][protocol=https]/bestaudio[protocol=https]":"bestvideo[ext=mp4][protocol=https][vcodec^=avc1][height<=1080]+bestaudio[ext=m4a][protocol=https]/best[ext=mp4][protocol=https][vcodec^=avc1][acodec!=none][height<=1080]/bestvideo[ext=mp4][protocol=https][vcodec^=avc1][height<=1080]";}
 static boolean sameQuality(JSONObject before,JSONObject after,boolean audioOnly){
  if(hasAudio(before)&&!hasAudio(after))return false;
  for(String key:audioOnly?new String[]{"abr"}:new String[]{"height","fps","abr"}){double old=metric(before,key),now=metric(after,key);if(old>0&&now<old-.01)return false;}return true;
 }
 private static double metric(JSONObject info,String key){double value=info.optDouble(key,0);JSONArray selected=info.optJSONArray("requested_formats");if(selected!=null)for(int n=0;n<selected.length();n++){JSONObject item=selected.optJSONObject(n);if(item!=null)value=Math.max(value,item.optDouble(key,0));}return value;}
 private static boolean hasAudio(JSONObject info){JSONArray selected=info.optJSONArray("requested_formats");if(selected==null)selected=new JSONArray().put(info);for(int n=0;n<selected.length();n++){JSONObject item=selected.optJSONObject(n);if(item==null)continue;String codec=item.optString("acodec");if(!codec.isEmpty()&&!codec.equals("none"))return true;if(item.optString("vcodec").equals("none")&&(item.optString("ext").equals("m4a")||item.optDouble("abr",0)>0))return true;}return false;}
 private JSONObject run(Context context,String source,boolean audioOnly,BooleanSupplier allowed,boolean twitter)throws Exception {
  initialize(context);if(closed||!allowed.getAsBoolean())throw new CancellationException();String platform=twitter?"X":"YouTube";
  ExtractorProxy active=new ExtractorProxy(()->!closed&&allowed.getAsBoolean(),twitter);proxy=active;
  ScheduledExecutorService monitor=Executors.newSingleThreadScheduledExecutor();
  monitor.scheduleAtFixedRate(()->{if(closed||!allowed.getAsBoolean()||active.idleMillis()>120000){timedOut=active.idleMillis()>120000;closed=true;active.close();YoutubeDL.getInstance().destroyProcessById(processId);}},0,100,TimeUnit.MILLISECONDS);
  try{
   YoutubeDLRequest request=new YoutubeDLRequest(source);
   for(String option:new String[]{"--ignore-config","--no-plugin-dirs","--no-playlist","--skip-download","--dump-single-json","--no-cache-dir","--no-check-formats"})request.addOption(option);
   if(!twitter)request.addOption("--no-warnings");
   request.addOption("--proxy",active.url());request.addOption("--socket-timeout",30);request.addOption("--retries",2);request.addOption("--extractor-retries",2);
   if(twitter){request.addOption("--extractor-args","twitter:api=graphql");request.addOption("-f","best[ext=mp4][protocol=https]/best");}else request.addOption("-f",format(audioOnly));
   String output=YoutubeDL.getInstance().execute(request,processId,null).getOut();
   if(timedOut)throw new ImportFailure(ImportFailure.Reason.TIMEOUT,platform+" stopped responding. Retry the import.");if(closed||!allowed.getAsBoolean())throw new CancellationException();if(output.length()>8*1024*1024)throw new ImportFailure(ImportFailure.Reason.EXTRACTION,platform+" returned too much metadata.");
   JSONObject info;try{info=new JSONObject(output);}catch(JSONException invalid){throw new ImportFailure(ImportFailure.Reason.EXTRACTION,platform+" returned unreadable metadata. Try again later.");}
   if(info.optBoolean("is_live")||info.optString("live_status").equals("is_upcoming"))throw new ImportFailure(ImportFailure.Reason.UNAVAILABLE,"Live and upcoming streams cannot be imported.");
   if(!twitter){double duration=info.optDouble("duration",0);if(!Double.isFinite(duration)||duration<=0)throw new ImportFailure(ImportFailure.Reason.EXTRACTION,"The source did not provide a valid video duration.");if(duration>1800.1)throw new ImportFailure(ImportFailure.Reason.LIMIT,"Video length is "+((int)duration/60)+":"+String.format(Locale.ROOT,"%02d",(int)duration%60)+". The limit is 30:00.");}
   return info;
  }catch(YoutubeDL.CanceledException e){if(timedOut)throw new ImportFailure(ImportFailure.Reason.TIMEOUT,platform+" stopped responding. Retry the import.");throw new CancellationException();}
  catch(YoutubeDLException e){if(timedOut)throw new ImportFailure(ImportFailure.Reason.TIMEOUT,platform+" stopped responding. Retry the import.");if(closed||!allowed.getAsBoolean())throw new CancellationException();throw ImportFailure.extractor(platform,e.getMessage());}
  finally{monitor.shutdownNow();active.close();YoutubeDL.getInstance().destroyProcessById(processId);proxy=null;}
 }
 @Override public void close(){closed=true;ExtractorProxy active=proxy;if(active!=null)active.close();YoutubeDL.getInstance().destroyProcessById(processId);}
}
