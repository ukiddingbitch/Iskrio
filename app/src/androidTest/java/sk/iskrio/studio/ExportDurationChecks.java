package sk.iskrio.studio;
import android.content.Context;import android.net.Uri;import android.media.*;import org.json.*;import java.io.*;

/** Full native MP4 render beyond the former ten-minute guard, plus indexed audio extraction. */
final class ExportDurationChecks {
 static JSONObject run(Context context)throws Exception {
  File input=new File(context.getCacheDir(),"export-long.mp4");
  try(RandomAccessFile source=new RandomAccessFile(input,"r")) {
   RemoteAudioSource.Reader reader=(at,n)->{synchronized(source){byte[] data=new byte[n];source.seek(at);source.readFully(data);return data;}};
   Mp4AudioMap index=Mp4AudioMap.read(input.length(),reader);
   if(index.times[index.times.length-1]<600000000L)throw new AssertionError("Fixture audio is not over ten minutes");
   File audio=new File(context.getCacheDir(),"long-audio.m4a");
   AudioOnlyDownload.copyRanges(input.length(),reader,audio,p->{},()->{});
   long audioMs=StudioMedia.audioDuration(context,Uri.fromFile(audio));audio.delete();
   if(audioMs<600000)throw new AssertionError("Long audio was truncated");
   JSONObject info=StudioMedia.importMedia(context,Uri.fromFile(input),false,p->{});
   StudioEngine engine=new StudioEngine(context,p->{});long started=System.nanoTime();
   try {
    JSONObject clip=new JSONObject().put("id","long-export").put("src",info.getString("src")).put("startMs",0).put("endMs",601000).put("speed",1).put("volume",1);
    JSONObject project=new JSONObject().put("w",160).put("h",90).put("bg","#000000").put("video",new JSONObject().put("mode","sequence").put("clips",new JSONArray().put(clip)));
    File output=engine.render(new JSONObject().put("project",project).put("size",160).put("fps",24).put("format","mp4"));
    MediaMetadataRetriever metadata=new MediaMetadataRetriever();long duration;
    try {metadata.setDataSource(output.getAbsolutePath());duration=Long.parseLong(metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));}finally{metadata.release();}
    if(Math.abs(duration-601000)>150)throw new AssertionError("Full export duration mismatch: "+duration);
    MediaExtractor extractor=new MediaExtractor();int videos=0,audios=0;
    try {extractor.setDataSource(output.getAbsolutePath());for(int i=0;i<extractor.getTrackCount();i++){String mime=extractor.getTrackFormat(i).getString("mime");if(mime.startsWith("video/"))videos++;if(mime.startsWith("audio/"))audios++;}}finally{extractor.release();}
    if(videos!=1||audios!=1)throw new AssertionError("Export streams missing");
    java.nio.file.Files.copy(output.toPath(),new File(context.getCacheDir(),"long-export-result.mp4").toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    return new JSONObject().put("exportMs",duration).put("audioOnlyMs",audioMs).put("videoStreams",videos).put("audioStreams",audios).put("renderElapsedMs",(System.nanoTime()-started)/1000000);
   } finally {engine.cleanup();File original=VideoStore.resolve(context,info.getString("src"));original.delete();original.getParentFile().delete();}
  }
 }
}
