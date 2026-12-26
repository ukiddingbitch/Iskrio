package sk.iskrio.studio;

import android.app.Instrumentation;
import android.content.Context;
import android.graphics.*;
import android.media.*;
import android.webkit.WebView;
import com.arthenica.ffmpegkit.*;
import okhttp3.*;
import org.json.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Deterministic transport faults plus explicitly requested, separately reported public HTTPS downloads. */
final class ImportAuditChecks {
 private static Response response(Request request,int code,byte[] bytes){return new Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code).message("Fixture").header("Content-Type","video/mp4").body(ResponseBody.create(bytes,MediaType.get("video/mp4"))).build();}
 static JSONObject faults(Context context)throws Exception {
  File source=File.createTempFile("import-fixture-",".mp4",context.getCacheDir());JSONObject result=new JSONObject();
  try{
   FFmpegSession generated=FFmpegKit.executeWithArguments(new String[]{"-hide_banner","-loglevel","error","-nostdin","-y","-f","lavfi","-i","color=c=red:s=160x90:r=24:d=1","-f","lavfi","-i","sine=frequency=440:sample_rate=48000:duration=1","-c:v","libx264","-preset","ultrafast","-pix_fmt","yuv420p","-c:a","aac","-t","1","-movflags","+faststart",source.getAbsolutePath()});if(!ReturnCode.isSuccess(generated.getReturnCode()))throw new AssertionError("Could not generate the synthetic fixture");byte[] bytes=Files.readAllBytes(source.toPath());
   OkHttpClient complete=new OkHttpClient.Builder().addInterceptor(chain->response(chain.request(),200,bytes)).build();
   try(LinkImporter task=new LinkImporter(()->true,complete)){File downloaded=task.download(context,"https://media.example.com/synthetic.mp4",n->{});try{if(!Arrays.equals(bytes,Files.readAllBytes(downloaded.toPath())))throw new AssertionError("Download bytes changed");result.put("completeDownload",OverlayExportChecks.decode(downloaded));}finally{downloaded.delete();}}
   OkHttpClient partial=new OkHttpClient.Builder().addInterceptor(chain->response(chain.request(),206,bytes).newBuilder().header("Content-Range","bytes 0-"+(bytes.length-1)+"/"+(bytes.length+1000)).build()).build();
   try(LinkImporter task=new LinkImporter(()->true,partial)){try{task.download(context,"https://media.example.com/partial.mp4",n->{});throw new AssertionError("Partial resource was accepted");}catch(ImportFailure error){if(error.reason!=ImportFailure.Reason.INCOMPLETE)throw error;result.put("unsolicitedPartialRejected",true);}}
   OkHttpClient playlist=new OkHttpClient.Builder().addInterceptor(chain->response(chain.request(),200,"#EXTM3U\n#EXT-X-VERSION:3\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII)).newBuilder().header("Content-Type","application/vnd.apple.mpegurl").build()).build();
   try(LinkImporter task=new LinkImporter(()->true,playlist)){try{task.download(context,"https://media.example.com/opaque-playlist",n->{});throw new AssertionError("Playlist accepted");}catch(ImportFailure error){if(error.reason!=ImportFailure.Reason.UNSUPPORTED)throw error;result.put("playlistClassifiedBeforeSniffing",true);}}
   OkHttpClient shortPartial=new OkHttpClient.Builder().addInterceptor(chain->response(chain.request(),206,new byte[8]).newBuilder().header("Content-Range","bytes 0-7/2000").build()).build();
   try(LinkImporter task=new LinkImporter(()->true,shortPartial)){try{task.download(context,"https://media.example.com/short-partial.mp4",n->{});throw new AssertionError("Short partial resource accepted");}catch(ImportFailure error){if(error.reason!=ImportFailure.Reason.INCOMPLETE)throw error;result.put("shortPartialClassifiedBeforeSniffing",true);}}
   AtomicInteger requests=new AtomicInteger();OkHttpClient limited=new OkHttpClient.Builder().addInterceptor(chain->{requests.incrementAndGet();return response(chain.request(),429,new byte[0]).newBuilder().header("Retry-After","60").build();}).build();
   try(LinkImporter task=new LinkImporter(()->true,limited)){try{task.download(context,"https://media.example.com/limited.mp4",n->{});throw new AssertionError("Rate limit ignored");}catch(ImportFailure error){if(error.reason!=ImportFailure.Reason.RATE_LIMIT||requests.get()!=1)throw new AssertionError("Rate limit was retried");result.put("rateLimitSingleRequest",true);}}
   AtomicBoolean gate=new AtomicBoolean(true);AtomicInteger seen=new AtomicInteger();OkHttpClient retry=new OkHttpClient.Builder().addInterceptor(chain->{seen.incrementAndGet();gate.set(false);return response(chain.request(),503,new byte[0]);}).build();
   try(LinkImporter task=new LinkImporter(gate::get,retry)){try{task.download(context,"https://media.example.com/cancel.mp4",n->{});throw new AssertionError("Gate cancellation ignored");}catch(CancellationException expected){if(seen.get()!=1)throw new AssertionError("Cancelled retry continued");result.put("retryCancellation",true);}}
   JSONObject format=new JSONObject().put("url","https://r1.googlevideo.com/videoplayback?expire=1");
   try(LinkImporter task=new LinkImporter(()->true,complete)){TransferFaultChecks.begin(task);try{task.youtubePart(context,format,new JSONObject(),100000,n->{});throw new AssertionError("Expired URL was used");}catch(ImportFailure error){if(error.reason!=ImportFailure.Reason.EXPIRED)throw error;result.put("expiredUrlRejectedBeforeTransfer",true);}}
   OkHttpClient redirect=new OkHttpClient.Builder().addInterceptor(chain->response(chain.request(),302,new byte[0]).newBuilder().header("Location","https://unrelated.example.com/file.mp4").build()).build();
   format.put("url","https://r1.googlevideo.com/videoplayback");try(LinkImporter task=new LinkImporter(()->true,redirect)){TransferFaultChecks.begin(task);try{task.youtubePart(context,format,new JSONObject(),100000,n->{});throw new AssertionError("YouTube destination policy bypassed");}catch(ImportFailure error){if(error.reason!=ImportFailure.Reason.SOURCE)throw error;result.put("youtubeRedirectHostRestricted",true);}}
   File[] temp=new File(context.getCacheDir(),"link-imports").listFiles();if(temp!=null&&temp.length>0)throw new AssertionError("Failed transfers leaked temporary files");result.put("cleanup",true);return result;
  }finally{source.delete();}
 }
 private static String token(Instrumentation test,String id)throws Exception {
  if(!id.matches("[0-9]{5,25}"))throw new AssertionError("Invalid fixture post ID");CountDownLatch ready=new CountDownLatch(1);AtomicReference<String> value=new AtomicReference<>();AtomicReference<WebView> view=new AtomicReference<>();
  test.runOnMainSync(()->{WebView web=new WebView(test.getTargetContext());view.set(web);web.getSettings().setJavaScriptEnabled(true);web.evaluateJavascript("((Number('"+id+"')/1e15)*Math.PI).toString(36).replace(/(0+|\\.)/g,'')",json->{try{value.set(new JSONArray("["+json+"]").getString(0));}catch(Exception ignored){}ready.countDown();});});
  try{if(!ready.await(15,TimeUnit.SECONDS)||value.get()==null)throw new AssertionError("Could not compute the UI token");return value.get();}finally{test.runOnMainSync(()->view.get().destroy());}
 }
 static JSONObject live(Instrumentation test,String source,boolean audioOnly)throws Exception {
  Context context=test.getTargetContext();AtomicBoolean gate=new AtomicBoolean(true);long at=System.nanoTime();File file=null;JSONObject report=new JSONObject().put("host",SafeUrlPolicy.parse(source).host()).put("audioOnly",audioOnly);
  try(LinkImporter task=new LinkImporter(gate::get)){
   try{
    JSONObject resolved=task.resolve(context,source,"");if(resolved.has("postId"))resolved=task.resolve(context,source,token(test,resolved.getString("postId")));JSONArray items=resolved.getJSONArray("items");if(items.length()==0)throw new AssertionError("Empty successful metadata");String selected=items.getJSONObject(0).getString("url");report.put("resolver",resolved.optString("resolver","existing-public-route")).put("options",items.length());
    if(YouTubeUrl.host(SafeUrlPolicy.parse(selected)))file=task.downloadYouTube(context,selected,audioOnly,n->{},()->{gate.set(false);task.close();});else file=audioOnly?task.downloadAudio(context,selected,n->{}):task.download(context,selected,n->{});
    gate.set(false);task.close();if(task.connectionCount()!=0)throw new AssertionError("Importer pool retained connections");report.put("bytes",file.length());if(audioOnly&&task.audioSourceSize()>0)report.put("sourceBytes",task.audioSourceSize()).put("receivedBytes",task.audioBytesReceived());String mime=LinkImporter.mediaType(file);report.put("mime",mime);
    if(mime.equals("image/gif")){pl.droidsonroids.gif.GifDrawable gif=new pl.droidsonroids.gif.GifDrawable(file);try{gif.stop();for(int n=0;n<gif.getNumberOfFrames();n++){Bitmap frame=gif.seekToFrameAndGet(n);frame.recycle();}report.put("frames",gif.getNumberOfFrames()).put("durationMs",gif.getDuration());}finally{gif.recycle();}}
    else if(mime.startsWith("image/")){Bitmap bitmap=BitmapFactory.decodeFile(file.getAbsolutePath());if(bitmap==null)throw new AssertionError("Image decode failed");report.put("width",bitmap.getWidth()).put("height",bitmap.getHeight());bitmap.recycle();}
    else {MediaExtractor metadata=new MediaExtractor();int videos=0,audios=0;try{metadata.setDataSource(file.getAbsolutePath());for(int n=0;n<metadata.getTrackCount();n++){String type=metadata.getTrackFormat(n).getString(MediaFormat.KEY_MIME);if(type.startsWith("video/"))videos++;if(type.startsWith("audio/"))audios++;}}finally{metadata.release();}if(audioOnly&&videos!=0)throw new AssertionError("Audio-only output contains video");report.put("decode",OverlayExportChecks.decode(file,videos>0,audios>0));}
    if(mime.startsWith("video/")){JSONObject imported=StudioMedia.importMedia(context,android.net.Uri.fromFile(file),audioOnly,n->{});try{report.put("localImport",true).put("importedDurationMs",imported.getLong("durationMs"));if(audioOnly&&!imported.optBoolean("hasAudio"))throw new AssertionError("Audio import lost its track");}finally{String local=imported.getString("src");if(audioOnly){File asset=StudioMedia.resolve(context,local);asset.delete();asset.getParentFile().delete();}else VideoStore.discard(context,local);}}
    report.put("status","downloaded-and-decoded").put("connectionsAfterClose",task.connectionCount());
   }catch(ImportFailure error){report.put("status","external-or-source-failure").put("category",error.reason.name()).put("message",error.getMessage()).put("diagnostic",ImportFailure.diagnostic(error));}
  }finally{gate.set(false);if(file!=null)file.delete();}
  return report.put("elapsedMs",(System.nanoTime()-at)/1000000);
 }
 private ImportAuditChecks(){}
}
