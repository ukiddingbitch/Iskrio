package sk.iskrio.studio;
import android.content.Context;import android.net.Uri;import org.json.*;import java.io.*;

final class PrecisionChecks {
 static JSONObject run(Context app,Context tests)throws Exception {
  JSONArray cases;try(InputStream in=tests.getAssets().open("ocr-precision/cases.json")){cases=new JSONArray(new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));}
  JSONArray results=new JSONArray();
  for(int n=0;n<cases.length();n++){
   JSONObject item=cases.getJSONObject(n),row=new JSONObject().put("id",item.getString("id")).put("expected",item.getString("expected"));File file=new File(app.getCacheDir(),"precision-test.jpg");
   try(InputStream in=tests.getAssets().open("ocr-precision/"+item.getString("file"));OutputStream out=new FileOutputStream(file)){in.transferTo(out);}
   for(String mode:new String[]{"baseline","candidate","auto"}){
    String profile=mode.equals("auto")?"Auto":item.getString(mode);
    if(mode.equals("candidate")){try(android.content.res.AssetFileDescriptor asset=app.getAssets().openFd("ocr/"+profile+".traineddata")){}catch(IOException unavailable){row.put("candidateSkipped","Trial model was not selected for distribution");continue;}}
    long start=System.nanoTime();OcrEngine.Result result=new OcrEngine().recognizeImage(app,Uri.fromFile(file),image->{},profile);row.put(mode,new JSONObject().put("text",result.text).put("confidence",result.confidence).put("ms",(System.nanoTime()-start)/1000000));
   }
   file.delete();results.put(row);
  }
  File report=new File(app.getCacheDir(),"precision-results.json");java.nio.file.Files.writeString(report.toPath(),new JSONObject().put("cases",results).toString());return new JSONObject().put("cases",results.length()).put("report",report.getAbsolutePath());
 }
}
