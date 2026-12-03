package sk.iskrio.studio;
import android.content.Context;import android.net.Uri;import android.media.MediaMetadataRetriever;import org.json.*;import java.io.*;

final class ExportPerfChecks {
 static JSONObject run(Context context)throws Exception {
  File input=new File(context.getCacheDir(),"perf-source.mp4");JSONObject info=StudioMedia.importMedia(context,Uri.fromFile(input),false,p->{});JSONArray reports=new JSONArray();
  try {
   for(String mode:new String[]{"single","layers"}){
    JSONObject project=new JSONObject().put("w",640).put("h",360).put("bg","#000000");JSONArray clips=new JSONArray();
    JSONObject first=new JSONObject(info.toString()).put("id","video-1").put("trackId","track-1").put("startMs",0).put("endMs",12000).put("speed",1).put("volume",1);clips.put(first);
    if(mode.equals("layers")){first.put("layerScale",.7).put("layerX",.35).put("layerY",.4);JSONObject second=new JSONObject(info.toString()).put("id","video-2").put("trackId","track-2").put("startMs",12000).put("endMs",20000).put("atMs",4000).put("speed",1).put("volume",.5).put("layerScale",.5).put("opacity",.7);clips.put(second);}
    project.put("video",new JSONObject().put("mode","tracks").put("tracks",new JSONArray().put(new JSONObject().put("id","track-1")).put(new JSONObject().put("id","track-2"))).put("clips",clips));
    JSONArray times=new JSONArray();
    for(int repeat=0;repeat<4;repeat++){
     StudioEngine engine=new StudioEngine(context,p->{});long start=System.nanoTime();
     try {File output=engine.render(new JSONObject().put("project",project).put("size",640).put("fps",30).put("format","mp4"));long elapsed=(System.nanoTime()-start)/1000000;MediaMetadataRetriever metadata=new MediaMetadataRetriever();try{metadata.setDataSource(output.getAbsolutePath());long ms=Long.parseLong(metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));if(Math.abs(ms-12000)>150)throw new AssertionError("Export duration mismatch: "+ms);}finally{metadata.release();}if(repeat>0)times.put(elapsed);if(repeat==3)java.nio.file.Files.copy(output.toPath(),new File(context.getCacheDir(),"perf-"+mode+".mp4").toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);}finally{engine.cleanup();}
    }
    reports.put(new JSONObject().put("mode",mode).put("warmRunsMs",times));
   }
  }finally{File original=VideoStore.resolve(context,info.getString("src"));original.delete();original.getParentFile().delete();}
  return new JSONObject().put("version",context.getPackageManager().getPackageInfo(context.getPackageName(),0).versionName).put("workloads",reports);
 }
}
