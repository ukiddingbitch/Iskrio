package sk.iskrio.studio;
import android.content.Context;
import com.yausername.youtubedl_android.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

/** yt-dlp performs metadata extraction only. Guarded OkHttp downloads the selected media. */
final class YouTubeExtractor implements AutoCloseable {
 private final String processId="iskrio-"+UUID.randomUUID();
 private volatile boolean closed,timedOut;
 private ExtractorProxy proxy;
 synchronized void initialize(Context context)throws Exception {
  YoutubeDL.getInstance().init(context);
  // The app resource overrides the wrapper's old bundled yt-dlp. Replace only on app version changes.
  File dir=new File(context.getNoBackupFilesDir(),"youtubedl-android/yt-dlp");File script=new File(dir,"yt-dlp"),stamp=new File(dir,"iskrio-version");
  String version=context.getPackageManager().getPackageInfo(context.getPackageName(),0).versionName;
  if(!stamp.isFile()||!java.nio.file.Files.readString(stamp.toPath()).equals(version)){
   File temp=new File(dir,"yt-dlp.tmp");try(InputStream in=context.getResources().openRawResource(sk.iskrio.studio.R.raw.ytdlp);OutputStream out=new FileOutputStream(temp)){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}if(!temp.renameTo(script))throw new IOException("Could not prepare YouTube import.");java.nio.file.Files.writeString(stamp.toPath(),version);
  }
 }
 JSONObject extract(Context context,String source,boolean audioOnly,BooleanSupplier allowed)throws Exception {
  initialize(context);if(closed||!allowed.getAsBoolean())throw new CancellationException();
  proxy=new ExtractorProxy(()->!closed&&allowed.getAsBoolean());
  ScheduledExecutorService monitor=Executors.newSingleThreadScheduledExecutor();
  monitor.scheduleAtFixedRate(()->{if(closed||!allowed.getAsBoolean()||proxy.idleMillis()>120000){timedOut=proxy.idleMillis()>120000;closed=true;proxy.close();YoutubeDL.getInstance().destroyProcessById(processId);}},0,100,TimeUnit.MILLISECONDS);
  try{
   YoutubeDLRequest request=new YoutubeDLRequest(YouTubeUrl.canonical(source));
   for(String option:new String[]{"--ignore-config","--no-plugin-dirs","--no-playlist","--skip-download","--dump-single-json","--no-cache-dir","--no-check-formats","--no-warnings"})request.addOption(option);
   request.addOption("--proxy",proxy.url());request.addOption("--socket-timeout",30);request.addOption("--retries",3);request.addOption("--extractor-retries",3);
   request.addOption("-f",audioOnly?"bestaudio[ext=m4a]/bestaudio":"best[ext=mp4][protocol=https][vcodec^=avc1][acodec!=none][height<=1080]/bestvideo[ext=mp4][protocol=https][vcodec^=avc1][height<=1080]+bestaudio[ext=m4a][protocol=https]/bestvideo[ext=mp4][protocol=https][vcodec^=avc1][height<=1080]");
   String output=YoutubeDL.getInstance().execute(request,processId,null).getOut();
   if(timedOut)throw new ImportFailure(ImportFailure.Reason.TIMEOUT,"YouTube stopped responding. Retry the import.");if(closed||!allowed.getAsBoolean())throw new CancellationException();if(output.length()>8*1024*1024)throw new ImportFailure(ImportFailure.Reason.SOURCE,"YouTube returned too much metadata.");
   JSONObject info=new JSONObject(output);double duration=info.optDouble("duration",0);
   if(info.optBoolean("is_live")||info.optString("live_status").equals("is_upcoming"))throw new ImportFailure(ImportFailure.Reason.UNAVAILABLE,"Live and upcoming streams cannot be imported.");
   if(!Double.isFinite(duration)||duration<=0||duration>1800.1)throw new ImportFailure(ImportFailure.Reason.LIMIT,"Video length is "+((int)duration/60)+":"+String.format(java.util.Locale.ROOT,"%02d",(int)duration%60)+". The limit is 30:00.");
   return info;
  }catch(YoutubeDL.CanceledException e){if(timedOut)throw new ImportFailure(ImportFailure.Reason.TIMEOUT,"YouTube stopped responding. Retry the import.");throw new CancellationException();}
  catch(YoutubeDLException e){if(timedOut)throw new ImportFailure(ImportFailure.Reason.TIMEOUT,"YouTube stopped responding. Retry the import.");if(closed||!allowed.getAsBoolean())throw new CancellationException();throw ImportFailure.youtube(e.getMessage());}
  finally{monitor.shutdownNow();proxy.close();YoutubeDL.getInstance().destroyProcessById(processId);}
 }
 @Override public void close(){closed=true;if(proxy!=null)proxy.close();YoutubeDL.getInstance().destroyProcessById(processId);}
}
