package sk.iskrio.studio;
import android.content.Context;import org.json.*;import java.io.*;

/** Live public-media timing; metadata and body transfer are measured separately. */
final class DownloadPerfChecks {
 static JSONObject run(Context context)throws Exception {return run(context,4);}
 static JSONObject run(Context context,int repeats)throws Exception {
  long start=System.nanoTime();JSONObject info;
  try(YouTubeExtractor extractor=new YouTubeExtractor()){info=extractor.extract(context,"https://youtu.be/KTkTXsySphk",false,()->true);}
  long metadata=(System.nanoTime()-start)/1000000;JSONArray formats=info.optJSONArray("requested_formats");if(formats!=null&&formats.length()!=1)throw new IllegalArgumentException("Benchmark needs one progressive format.");JSONObject format=formats==null?info:formats.getJSONObject(0);
  JSONArray times=new JSONArray();String expected=null;long bytes=0;
  for(int n=0;n<repeats;n++)try(LinkImporter importer=new LinkImporter(()->true)){
   TransferFaultChecks.begin(importer);long began=System.nanoTime();File file=importer.youtubePart(context,format,info,MediaLimits.VIDEO_BYTES,p->{});long elapsed=(System.nanoTime()-began)/1000000;
   try{bytes=file.length();java.security.MessageDigest digest=java.security.MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(file)){byte[] buffer=new byte[65536];int count;while((count=in.read(buffer))!=-1)digest.update(buffer,0,count);}StringBuilder encoded=new StringBuilder();for(byte value:digest.digest())encoded.append(String.format(java.util.Locale.ROOT,"%02x",value&255));String hash=encoded.toString();if(expected==null)expected=hash;else if(!expected.equals(hash))throw new AssertionError("Repeated downloads differ");if(n>0||repeats==1)times.put(elapsed);}finally{file.delete();}
  }
  return new JSONObject().put("version",context.getPackageManager().getPackageInfo(context.getPackageName(),0).versionName).put("publicVideoId","KTkTXsySphk").put("formatId",format.optString("format_id")).put("bytes",bytes).put("sha256",expected).put("metadataMs",metadata).put("bodyRunsMs",times).put("warmupExcluded",repeats>1);
 }
}
