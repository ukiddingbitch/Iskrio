package sk.iskrio.studio;
import okhttp3.HttpUrl;
/** Exact public video links only; playlists, cookies and arbitrary extractor options are excluded. */
final class YouTubeUrl {
 static boolean host(HttpUrl u){return u.host().equals("youtu.be")||u.host().equals("youtube.com")||u.host().endsWith(".youtube.com")||u.host().equals("youtube-nocookie.com")||u.host().endsWith(".youtube-nocookie.com");}
 static boolean mediaHost(HttpUrl u){return u.host().equals("googlevideo.com")||u.host().endsWith(".googlevideo.com");}
 static String canonical(String source){HttpUrl u=SafeUrlPolicy.parse(source);if(!host(u))throw new IllegalArgumentException("Paste a YouTube video link.");String id=null;String path=u.encodedPath();
  if(u.host().equals("youtu.be")){if(u.pathSegments().size()==1||u.pathSegments().size()==2&&u.pathSegments().get(1).isEmpty())id=u.pathSegments().get(0);}
  else if(path.equals("/watch"))id=u.queryParameter("v");
  else {java.util.regex.Matcher m=java.util.regex.Pattern.compile("/(?:shorts|embed|live)/([A-Za-z0-9_-]{11})/?").matcher(path);if(m.matches())id=m.group(1);}
  if(id==null||!id.matches("[A-Za-z0-9_-]{11}"))throw new IllegalArgumentException("Paste a YouTube video or Shorts link, not a playlist or channel.");
  return "https://www.youtube.com/watch?v="+id;
 }
 private YouTubeUrl(){}
}
