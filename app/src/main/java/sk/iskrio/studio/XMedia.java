package sk.iskrio.studio;

import okhttp3.HttpUrl;
import org.json.*;
import java.util.*;
import java.util.regex.*;

/** Public X post normalization and bounded translation of maintained extractor metadata. */
final class XMedia {
 private static final Pattern POST=Pattern.compile("^/(?:[A-Za-z0-9_]+/status|i/web/status)/([0-9]{5,25})(?:/.*)?$");
 static String id(HttpUrl url){if(!SafeUrlPolicy.isX(url))throw new IllegalArgumentException("Paste a public X post link.");Matcher m=POST.matcher(url.encodedPath());if(!m.matches())throw new IllegalArgumentException("Paste a link to a public X post, not a profile or search page.");return m.group(1);}
 static String canonical(HttpUrl url){return "https://x.com/i/status/"+id(url);}
 static boolean fallback(ImportFailure error){return error.reason==ImportFailure.Reason.BLOCKED||error.reason==ImportFailure.Reason.EXTRACTION||error.reason==ImportFailure.Reason.FORMAT;}
 static JSONArray items(JSONObject info)throws JSONException {
  JSONArray entries=info.optJSONArray("entries"),out=new JSONArray();if(entries==null)entries=new JSONArray().put(info);Set<String> seen=new HashSet<>();
  for(int n=0;n<Math.min(16,entries.length())&&out.length()<16;n++){
   JSONObject entry=entries.optJSONObject(n);if(entry==null)continue;double duration=entry.optDouble("duration",0);if(Double.isFinite(duration)&&duration>1800.1)throw new IllegalArgumentException("Choose media up to 30 minutes long.");
   JSONArray raw=entry.optJSONArray("formats");if(raw==null)raw=new JSONArray().put(entry);List<JSONObject> formats=new ArrayList<>();
   for(int f=0;f<raw.length();f++){JSONObject format=raw.optJSONObject(f);if(format==null)continue;String codec=format.optString("vcodec");if(format.optString("ext").equals("mp4")&&!codec.equals("none")&&format.optString("protocol","https").equals("https"))formats.add(format);}
   formats.sort((a,b)->Double.compare(b.optDouble("tbr",b.optDouble("bitrate",0)),a.optDouble("tbr",a.optDouble("bitrate",0))));int added=0;
   for(JSONObject format:formats){try{HttpUrl url=SafeUrlPolicy.parse(format.optString("url"));if(!(url.host().equals("twimg.com")||url.host().endsWith(".twimg.com"))||!seen.add(url.toString()))continue;String label="Video";int w=format.optInt("width"),h=format.optInt("height");if(w>0&&h>0)label+=" · "+w+"x"+h;out.put(LinkImporter.candidate(url.toString(),label,"video").put("group","x-"+n));if(++added==4||out.length()==16)break;}catch(IllegalArgumentException ignored){}}
  }
  return out;
 }
 private XMedia(){}
}
