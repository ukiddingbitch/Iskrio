package sk.iskrio.studio;

import android.content.Context;
import okhttp3.*;
import org.json.*;
import java.io.*;
import java.net.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.IntConsumer;
import java.util.function.BooleanSupplier;
import java.util.regex.*;

/** Explicit, cancellable online import. No HTML, scripts, cookies or login. */
final class LinkImporter implements AutoCloseable {
    static final long MAX_MEDIA=MediaLimits.VIDEO_BYTES;
    private final OkHttpClient client;
    private final BooleanSupplier internetAccess;
    private volatile Call currentCall;
    private final Set<Call> activeCalls=ConcurrentHashMap.newKeySet();
    private void cancelCalls(){for(Call call:activeCalls)call.cancel();}
    private OkHttpClient tracked(OkHttpClient base){return base.newBuilder().eventListener(new okhttp3.EventListener(){@Override public void callStart(Call c){if(closed||cancelled||!internetAccess.getAsBoolean())c.cancel();}}).build();}
    private Response owned(Response response,Call call){
        ResponseBody body=response.body();if(body==null){activeCalls.remove(call);return response;}
        return response.newBuilder().body(new ResponseBody(){
            private final okio.BufferedSource source=okio.Okio.buffer(new okio.ForwardingSource(body.source()){
                @Override public void close()throws IOException{try{super.close();}finally{activeCalls.remove(call);}}
            });
            @Override public MediaType contentType(){return body.contentType();}
            @Override public long contentLength(){return body.contentLength();}
            @Override public okio.BufferedSource source(){return source;}
        }).build();
    }

    private volatile boolean cancelled,closed;private volatile long audioReceived,audioSourceSize;
    private volatile long deadline;
    private volatile String progressPhase="Downloading media";
    String progressPhase(){return progressPhase;}
    private void activity(){deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(120);}
    private volatile YouTubeExtractor youtube;
    private volatile com.arthenica.ffmpegkit.FFmpegSession youtubeMux;
    LinkImporter(){this(()->false);}
    LinkImporter(BooleanSupplier internetAccess,OkHttpClient injectedClient){this.internetAccess=internetAccess;this.client=tracked(injectedClient);}
    LinkImporter(BooleanSupplier internetAccess){
        this.internetAccess=internetAccess;
        client=tracked(new OkHttpClient.Builder().dns(hostname->{check();java.util.List<java.net.InetAddress> addresses=SafeUrlPolicy.resolve(hostname);check();return addresses;}).proxy(Proxy.NO_PROXY)
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
            .cookieJar(CookieJar.NO_COOKIES).authenticator(Authenticator.NONE).proxyAuthenticator(Authenticator.NONE)
            .connectionSpecs(Collections.singletonList(ConnectionSpec.MODERN_TLS))
            .connectTimeout(20,TimeUnit.SECONDS).readTimeout(45,TimeUnit.SECONDS).callTimeout(0,TimeUnit.SECONDS).build());
    }
    void cancel(){cancelled=true;cancelCalls();com.arthenica.ffmpegkit.FFmpegSession mux=youtubeMux;if(mux!=null)com.arthenica.ffmpegkit.FFmpegKit.cancel(mux.getSessionId());YouTubeExtractor extractor=youtube;if(extractor!=null)extractor.close();Call call=currentCall;if(call!=null)call.cancel();}
    boolean isCancelled(){return cancelled;}
    long audioBytesReceived(){return audioReceived;}
    long audioSourceSize(){return audioSourceSize;}
    int connectionCount(){return client.connectionPool().connectionCount();}
    @Override public synchronized void close(){if(closed)return;closed=true;cancelCalls();YouTubeExtractor extractor=youtube;if(extractor!=null)extractor.close();Call call=currentCall;if(call!=null)call.cancel();client.dispatcher().cancelAll();client.connectionPool().evictAll();client.dispatcher().executorService().shutdown();currentCall=null;}
    private void begin(){if(closed||cancelled)throw new CancellationException();if(!internetAccess.getAsBoolean())throw new IllegalArgumentException("Internet access is off.");activity();}
    private void check(){if(cancelled||closed||!internetAccess.getAsBoolean())throw new CancellationException();if(System.nanoTime()>deadline)throw new IllegalArgumentException("The source stopped responding. Retry the import.");}
    private Response get(HttpUrl initial,String accept)throws IOException {return get(initial,accept,false);}
    private Response get(HttpUrl initial,String accept,boolean stopBeforeX)throws IOException {return get(initial,accept,stopBeforeX,null);}
    private Response get(HttpUrl initial,String accept,boolean stopBeforeX,String range)throws IOException {return get(initial,accept,stopBeforeX,range,Collections.emptyMap());}
    private void retryPause(int attempt)throws IOException {retryPauseMillis(ImportTransport.delayMillis(attempt,null,System.currentTimeMillis()));}
    private void retryPauseMillis(long delay)throws IOException {for(long left=delay;left>0;left-=100){check();try{Thread.sleep(Math.min(100,left));}catch(InterruptedException e){Thread.currentThread().interrupt();throw new InterruptedIOException("Import interrupted.");}}}
    private Response get(HttpUrl initial,String accept,boolean stopBeforeX,String range,Map<String,String> headers)throws IOException {return get(initial,accept,stopBeforeX,range,headers,false);}
    private Response get(HttpUrl initial,String accept,boolean stopBeforeX,String range,Map<String,String> headers,boolean youtubeMedia)throws IOException {
        HttpUrl url=SafeUrlPolicy.parse(initial.toString());Set<String> visited=new HashSet<>();
        for(int redirects=0;redirects<=5;redirects++){
            check();if(youtubeMedia&&!YouTubeUrl.mediaHost(url))throw new ImportFailure(ImportFailure.Reason.SOURCE,"Unexpected YouTube media redirect.");if(!visited.add(url.toString()))throw new IOException("Redirect loop.");
            if(stopBeforeX&&(SafeUrlPolicy.isX(url)||YouTubeUrl.host(url)))return new Response.Builder().request(new Request.Builder().url(url).build()).protocol(Protocol.HTTP_1_1).code(200).message("Resolved").body(ResponseBody.create(new byte[0],null)).build();
            Request.Builder requestBuilder=new Request.Builder().url(url).get();if(range!=null)requestBuilder.header("Range",range).header("Accept-Encoding","identity");requestBuilder.header("Accept-Language","en");Request request;
            for(Map.Entry<String,String> entry:headers.entrySet())requestBuilder.header(entry.getKey(),entry.getValue());
            request=requestBuilder.header("Accept",accept).header("User-Agent",headers.getOrDefault("User-Agent","Iskrio/2.9 (Android)")).header("Accept-Encoding","identity").build();
            Response response=null;
            for(int attempt=0;attempt<3;attempt++){
                check();Call call=client.newCall(request);currentCall=call;activeCalls.add(call);
                try{response=owned(call.execute(),call);activity();check();int code=response.code();if(ImportTransport.retryable(code)&&attempt<2){long pause=ImportTransport.delayMillis(attempt,response.header("Retry-After"),System.currentTimeMillis());if(pause>=0){response.close();retryPauseMillis(pause);continue;}}break;}
                catch(IOException e){activeCalls.remove(call);if(response!=null)response.close();check();if(e instanceof javax.net.ssl.SSLException||attempt==2)throw e;retryPause(attempt);}
                catch(RuntimeException e){activeCalls.remove(call);if(response!=null)response.close();throw e;}
            }
            if(response==null)throw new IOException("No response.");
            int status=response.code();
            if(status==301||status==302||status==303||status==307||status==308){
                String location=response.header("Location");HttpUrl next=location==null?null:url.resolve(location);response.close();
                if(next==null)throw new IOException("Invalid redirect.");url=SafeUrlPolicy.parse(next.toString());continue;
            }
            if(!response.isSuccessful()){
                response.close();
                throw ImportFailure.http(status,url.host(),range==null?"request":"download");
            }
            return response;
        }
        throw new IllegalArgumentException("This link redirects too many times.");
    }
    private byte[] smallBody(Response response,int limit)throws IOException {
        ResponseBody body=response.body();if(body==null)throw new IOException("Empty response.");
        if(body.contentLength()>limit)throw new IllegalArgumentException("The response is too large.");
        try(InputStream in=body.byteStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1){check();activity();if(out.size()+n>limit)throw new IllegalArgumentException("The response is too large.");out.write(buffer,0,n);}return out.toByteArray();
        }
    }
    JSONObject resolve(String source,String token)throws Exception {return resolve(null,source,token);}
    JSONObject resolve(Context context,String source,String token)throws Exception {
        begin();
        HttpUrl url=SafeUrlPolicy.parse(source);
        if(YouTubeUrl.host(url))return new JSONObject().put("items",new JSONArray().put(candidate(YouTubeUrl.canonical(source),"YouTube video","video")));
        if(url.host().equals("t.co"))try(Response response=get(url,"*/*",true)){url=SafeUrlPolicy.parse(response.request().url().toString());}
        if(YouTubeUrl.host(url))return youtubeCandidate(url);
        if(!SafeUrlPolicy.isX(url)){
            try(Response response=get(url,"text/html, application/xhtml+xml, image/*, video/*, application/octet-stream;q=0.8",true)){
                url=SafeUrlPolicy.parse(response.request().url().toString());
                if(YouTubeUrl.host(url))return youtubeCandidate(url);
                if(!SafeUrlPolicy.isX(url)){
                    String type=response.header("Content-Type","").toLowerCase(Locale.ROOT);
                    String prefix=new String(response.peekBody(512).bytes(),StandardCharsets.UTF_8).trim().toLowerCase(Locale.ROOT);
                    boolean html=type.contains("text/html")||type.contains("application/xhtml+xml")||prefix.startsWith("<!doctype html")||prefix.startsWith("<html");
                    if(!html){check();return new JSONObject().put("items",new JSONArray().put(candidate(url.toString(),"Media","unknown")));}
                    java.nio.charset.Charset charset=response.body()!=null&&response.body().contentType()!=null?response.body().contentType().charset(StandardCharsets.UTF_8):StandardCharsets.UTF_8;
                    java.util.List<PageMediaResolver.Media> media=PageMediaResolver.resolve(new String(smallBody(response,2*1024*1024),charset),url.toString());check();
                    if(media.isEmpty())throw new ImportFailure(ImportFailure.Reason.UNSUPPORTED,"This page does not expose a supported media file. Try a direct HTTPS media link.");
                    JSONArray items=new JSONArray();int index=0;for(PageMediaResolver.Media item:media){String label=item.kind.equals("gif")?"GIF":item.kind.equals("video")?"Video":"Image";if(media.size()>1)label+=" "+(++index);items.put(candidate(item.url,label,item.kind));}
                    return new JSONObject().put("items",items);
                }
            }
        }
        String id=XMedia.id(url);
        if(token==null||token.isEmpty())return new JSONObject().put("postId",id);
        if(!token.matches("[a-z0-9]{1,64}"))throw new IllegalArgumentException("Invalid post identifier.");
        ImportFailure primary;try{return syndication(id,token);}catch(ImportFailure error){if(context==null||!XMedia.fallback(error))throw error;primary=error;}
        progressPhase="Checking public X media";YouTubeExtractor extractor=new YouTubeExtractor();youtube=extractor;
        try{JSONObject info=extractor.extractX(context,XMedia.canonical(url),()->!cancelled&&!closed&&internetAccess.getAsBoolean());activity();check();JSONArray items=XMedia.items(info);if(items.length()==0)throw new ImportFailure(ImportFailure.Reason.FORMAT,"No supported downloadable video was found in this X post. Try a direct media link.");return new JSONObject().put("items",items).put("resolver","x-extractor");}
        catch(ImportFailure error){error.addSuppressed(primary);throw error;}
        finally{extractor.close();if(youtube==extractor)youtube=null;}
    }
    private static JSONObject youtubeCandidate(HttpUrl url)throws JSONException {return new JSONObject().put("items",new JSONArray().put(candidate(YouTubeUrl.canonical(url.toString()),"YouTube video","video")));}
    private JSONObject syndication(String id,String token)throws Exception {
        HttpUrl metadata=SafeUrlPolicy.parse("https://cdn.syndication.twimg.com/tweet-result").newBuilder().addQueryParameter("id",id).addQueryParameter("lang","en").addQueryParameter("token",token).build();
        JSONObject tweet;
        try(Response response=get(metadata,"application/json")){
            if(!response.header("Content-Type","").toLowerCase(Locale.ROOT).contains("application/json"))throw new ImportFailure(ImportFailure.Reason.EXTRACTION,"X returned an unexpected metadata response.");
            try{tweet=new JSONObject(new String(smallBody(response,2*1024*1024),StandardCharsets.UTF_8));}catch(JSONException invalid){throw new ImportFailure(ImportFailure.Reason.EXTRACTION,"X returned unreadable metadata. Try again later.");}
        }
        if(tweet.optString("__typename").equals("TweetTombstone"))throw new ImportFailure(ImportFailure.Reason.UNAVAILABLE,"This X post is unavailable.");
        if(tweet.length()==0)throw new ImportFailure(ImportFailure.Reason.EXTRACTION,"X returned empty metadata. Try again later.");
        JSONArray errors=tweet.optJSONArray("errors");if(errors!=null&&errors.length()>0)throw ImportFailure.extractor("X",errors.optJSONObject(0)==null?"metadata error":errors.optJSONObject(0).optString("message"));
        JSONArray items=mediaFromTweet(tweet);if(items.length()==0&&tweet.optJSONObject("quoted_tweet")!=null)items=mediaFromTweet(tweet.getJSONObject("quoted_tweet"));
        if(items.length()==0)throw new ImportFailure(ImportFailure.Reason.FORMAT,"No downloadable media was found in this X post.");return new JSONObject().put("items",items).put("resolver","x-syndication");
    }
    static JSONObject candidate(String url,String label,String kind)throws JSONException{return new JSONObject().put("url",url).put("label",label).put("kind",kind);}
    private static void add(JSONArray list,Set<String> seen,String source,String label,String kind)throws JSONException {
        try{HttpUrl url=SafeUrlPolicy.parse(source);if(!url.host().equals("twimg.com")&&!url.host().endsWith(".twimg.com"))return;
            if(seen.add(url.toString())&&list.length()<16)list.put(candidate(url.toString(),label,kind));
        }catch(IllegalArgumentException ignored){}
    }
    static JSONArray mediaFromTweet(JSONObject tweet)throws JSONException {
        JSONArray result=new JSONArray();Set<String> seen=new HashSet<>();JSONArray media=tweet.optJSONArray("mediaDetails");
        if(media!=null)for(int i=0;i<media.length()&&result.length()<16;i++){
            JSONObject item=media.optJSONObject(i);if(item==null)continue;String type=item.optString("type");
            if(type.equals("photo"))add(result,seen,item.optString("media_url_https"),"Photo "+(i+1),"image");
            else if(type.equals("video")||type.equals("animated_gif")){
                JSONObject info=item.optJSONObject("video_info");JSONArray variants=info==null?null:info.optJSONArray("variants");
                if(variants!=null){List<JSONObject> mp4=new ArrayList<>();for(int v=0;v<variants.length();v++){JSONObject variant=variants.optJSONObject(v);if(variant!=null&&variant.optString("content_type").equals("video/mp4"))mp4.add(variant);}
                    mp4.sort((a,b)->Long.compare(b.optLong("bitrate"),a.optLong("bitrate")));
                    for(int v=0;v<Math.min(4,mp4.size());v++){String src=mp4.get(v).optString("url"),label=type.equals("animated_gif")?"GIF":"Video";Matcher size=Pattern.compile("/([0-9]{2,5}x[0-9]{2,5})/").matcher(src);if(size.find())label+=" · "+size.group(1);else if(mp4.size()>1)label+=" · quality "+(v+1);int before=result.length();add(result,seen,src,label,"video");if(result.length()>before)result.getJSONObject(result.length()-1).put("group","x-"+i);}
                }
            }
        }
        if(result.length()==0){JSONArray photos=tweet.optJSONArray("photos");if(photos!=null)for(int i=0;i<photos.length();i++){JSONObject photo=photos.optJSONObject(i);if(photo!=null)add(result,seen,photo.optString("url"),"Photo "+(i+1),"image");}
            JSONObject video=tweet.optJSONObject("video");JSONArray variants=video==null?null:video.optJSONArray("variants");if(variants!=null)for(int i=0;i<variants.length();i++){JSONObject v=variants.optJSONObject(i);if(v!=null&&v.optString("type").equals("video/mp4"))add(result,seen,v.optString("src"),"Video","video");}
        }
        return result;
    }
    static long rangeSize(String header,long offset,int requested){
        if(header==null)throw new IllegalArgumentException("This server does not support audio-only range downloads.");
        Matcher match=Pattern.compile("bytes ([0-9]+)-([0-9]+)/([0-9]+)").matcher(header);if(!match.matches())throw new IllegalArgumentException("Invalid audio download range.");
        try{long first=Long.parseLong(match.group(1)),last=Long.parseLong(match.group(2)),total=Long.parseLong(match.group(3));if(total<1||total>MediaLimits.VIDEO_BYTES||first!=offset||last!=Math.min(total-1,offset+requested-1))throw new IllegalArgumentException("Invalid audio download range.");return total;}catch(NumberFormatException e){throw new IllegalArgumentException("Invalid audio download range.");}
    }
    File downloadAudio(Context context,String source,IntConsumer progress)throws Exception {
        begin();HttpUrl url=SafeUrlPolicy.parse(source);final long[] size={-1},received={0};final String[] tag={null};
        RemoteAudioSource.Reader reader=(offset,length)->{check();try(Response response=get(url,"audio/*, video/mp4, application/octet-stream",false,"bytes="+offset+"-"+(offset+length-1))){
            if(response.code()!=206)throw new IllegalArgumentException("This server cannot download audio separately. No full video was downloaded.");long total=rangeSize(response.header("Content-Range"),offset,length);synchronized(size){if(size[0]<0)size[0]=total;else if(size[0]!=total)throw new IllegalArgumentException("This media changed during download.");String current=response.header("ETag");if(tag[0]==null)tag[0]=current;else if(current!=null&&!tag[0].equals(current))throw new IllegalArgumentException("This media changed during download.");}
            byte[] data=smallBody(response,length);if(data.length!=(int)Math.min(length,total-offset))throw new IOException("Incomplete audio range.");synchronized(size){received[0]+=data.length;audioReceived=received[0];audioSourceSize=total;if(received[0]>128L*1024*1024)throw new IllegalArgumentException("This source requires too much data for audio-only import. No full video was saved.");}return data;
        }};
        byte[] initial=reader.read(0,16);File folder=new File(context.getCacheDir(),"link-imports");if(!folder.isDirectory()&&!folder.mkdirs())throw new IOException("Could not create temporary storage.");File output=new File(folder,UUID.randomUUID()+".audio");boolean complete=false;
        try{if(AudioOnlyDownload.elementaryAudio(initial))AudioOnlyDownload.copyElementary(size[0],reader,output,progress,this::check);else AudioOnlyDownload.copyRanges(size[0],reader,output,progress,this::check);check();complete=true;return output;}finally{currentCall=null;if(!complete)output.delete();}
    }
    File download(Context context,String source,IntConsumer progress)throws Exception {
        begin();
        File folder=new File(context.getCacheDir(),"link-imports");if(!folder.isDirectory()&&!folder.mkdirs())throw new IOException("Could not create temporary storage.");
        File file=new File(folder,UUID.randomUUID()+".media");boolean complete=false;
        try(Response response=get(SafeUrlPolicy.parse(source),"image/*, video/mp4, video/webm, application/octet-stream;q=0.8")){
            ResponseBody body=response.body();if(body==null)throw new IOException("The response is empty.");
            String content=response.header("Content-Type","").toLowerCase(Locale.ROOT);
            if(content.contains("mpegurl")||content.contains("dash+xml"))throw new ImportFailure(ImportFailure.Reason.UNSUPPORTED,"Streaming playlists are not supported. Use a direct MP4 or WebM link.");
            if(content.contains("text/html")||content.contains("image/svg")||content.contains("javascript"))throw new IllegalArgumentException("This is a webpage or unsupported format. Paste a share-page link or a direct media link.");
            long length=ImportTransport.completeLength(response.code(),response.header("Content-Range"),body.contentLength());
            byte[] head=response.peekBody(32).bytes();String detected=mediaType(head,head.length);long limit=detected.startsWith("video/")?MediaLimits.VIDEO_BYTES:MediaLimits.IMAGE_BYTES;
            if(length>limit)throw new IllegalArgumentException(detected.startsWith("video/")?"This video exceeds the 2 GiB import limit.":"This image/GIF exceeds the 40 MB import limit.");
            if(context.getCacheDir().getUsableSpace()<(length>0?length:64L*1024*1024)+32L*1024*1024)throw new IllegalArgumentException("Free more storage before downloading this media.");
            try(InputStream in=body.byteStream();OutputStream out=new FileOutputStream(file)){
                byte[] buffer=new byte[65536];long total=0;int n,last=-2;
                while((n=in.read(buffer))!=-1){check();activity();total+=n;if(total>limit)throw new IllegalArgumentException(detected.startsWith("video/")?"This video exceeds the 2 GiB import limit.":"This image/GIF exceeds the 40 MB import limit.");out.write(buffer,0,n);int percent=length>0?(int)Math.min(100,total*100/length):-1;if(percent!=last){last=percent;progress.accept(percent);}}
                if(total==0)throw new IOException("The file is empty.");
                if(length>=0&&total!=length)throw new IOException("The download is incomplete.");
            }
            mediaType(file);check();complete=true;return file;
        }finally{currentCall=null;if(!complete)file.delete();}
    }
    File youtubePart(Context context,JSONObject format,JSONObject info,long budget,IntConsumer progress)throws Exception {
        HttpUrl url=SafeUrlPolicy.parse(format.getString("url"));if(ImportTransport.expired(url.queryParameter("expire"),System.currentTimeMillis()/1000))throw new ImportFailure(ImportFailure.Reason.EXPIRED,"The media link expired. Refreshing the source link.");if(!YouTubeUrl.mediaHost(url))throw new ImportFailure(ImportFailure.Reason.SOURCE,"Unexpected YouTube media host.");
        Map<String,String> headers=new HashMap<>();JSONObject h=format.optJSONObject("http_headers");if(h==null)h=info.optJSONObject("http_headers");if(h!=null){String ua=h.optString("User-Agent");if(!ua.isEmpty()&&ua.length()<=512&&!ua.contains("\r")&&!ua.contains("\n"))headers.put("User-Agent",ua);}
        File folder=new File(context.getCacheDir(),"link-imports");if(!folder.isDirectory()&&!folder.mkdirs())throw new ImportFailure(ImportFailure.Reason.STORAGE,"Could not create temporary storage.");File out=new File(folder,UUID.randomUUID()+".media");boolean complete=false;long offset=0,size=-1;String tag=null;int failures=0;
        try(RandomAccessFile file=new RandomAccessFile(out,"rw")){
            while(size<0||offset<size){check();if(context.getCacheDir().getUsableSpace()<48L*1024*1024)throw new ImportFailure(ImportFailure.Reason.STORAGE,"Not enough free storage for this import.");long end=offset+4L*1024*1024-1;
                try(Response response=get(url,"*/*",false,"bytes="+offset+"-"+end,headers,true)){
                    long total;if(response.code()==206){String rangeHeader=response.header("Content-Range");if(rangeHeader!=null)try{if(Long.parseLong(rangeHeader.substring(rangeHeader.lastIndexOf('/')+1))>budget)throw new ImportFailure(ImportFailure.Reason.LIMIT,"This import exceeds the 2 GiB total limit.");}catch(NumberFormatException ignored){}total=rangeSize(rangeHeader,offset,4*1024*1024);}else if(response.code()==200&&offset==0){total=response.body()==null?-1:response.body().contentLength();}else throw new ImportFailure(ImportFailure.Reason.SOURCE,"The media server did not honor the download range.");
                    if(total>budget)throw new ImportFailure(ImportFailure.Reason.LIMIT,"This import exceeds the 2 GiB total limit.");if(size>0&&total>0&&size!=total)throw new ImportFailure(ImportFailure.Reason.SOURCE,"The media changed during download. Retry the link.");if(total>0)size=total;
                    String current=response.header("ETag");if(tag==null)tag=current;else if(current!=null&&!tag.equals(current))throw new ImportFailure(ImportFailure.Reason.SOURCE,"The media changed during download.");
                    if(response.body()==null)throw new IOException("Empty response.");long expected=response.code()==206?Math.min(end+1,size):size;
                    try(InputStream in=response.body().byteStream()){byte[] buffer=new byte[32768];int n;file.seek(offset);while((n=in.read(buffer))!=-1){check();activity();if(offset+n>budget)throw new ImportFailure(ImportFailure.Reason.LIMIT,"This import exceeds the 2 GiB total limit.");if(expected>0&&offset+n>expected)throw new ImportFailure(ImportFailure.Reason.SOURCE,"The media server returned an invalid range.");file.write(buffer,0,n);offset+=n;progress.accept(size>0?(int)Math.min(99,offset*100/size):-1);}if(expected>0&&offset!=expected)throw new EOFException("Incomplete media range.");if(size<0)size=offset;}
                    failures=0;
                    if(offset<size&&size>8L*1024*1024){
                        final long totalSize=size;
                        RangeDownload.remaining(out,offset,size,tag,(start,finish)->get(url,"*/*",false,"bytes="+start+"-"+finish,headers,true),()->{check();if(context.getCacheDir().getUsableSpace()<48L*1024*1024)throw new IllegalArgumentException("Not enough free storage for this import.");},this::activity,this::cancelCalls,progress);
                        offset=totalSize;
                    }
                }catch(IOException e){if(e instanceof ImportFailure||++failures>2)throw e;check();retryPause(failures-1);}
            }
            if(offset==0)throw new ImportFailure(ImportFailure.Reason.INCOMPLETE,"The downloaded file is empty.");mediaType(out);check();progress.accept(100);complete=true;return out;
        }finally{if(!complete)out.delete();}
    }
    File downloadYouTube(Context context,String source,boolean audioOnly,IntConsumer progress,Runnable networkFinished)throws Exception {
        JSONObject[] previous={null};for(int attempt=0;attempt<2;attempt++)try{return youtubeAttempt(context,source,audioOnly,progress,networkFinished,previous);}catch(ImportFailure error){if(attempt!=0||!ImportTransport.refresh(error))throw error;check();progressPhase="Refreshing media link";}
        throw new ImportFailure(ImportFailure.Reason.DOWNLOAD,"Could not refresh the media link.");
    }
    private File youtubeAttempt(Context context,String source,boolean audioOnly,IntConsumer progress,Runnable networkFinished,JSONObject[] previous)throws Exception {
        begin();YouTubeExtractor extractor=new YouTubeExtractor();youtube=extractor;
        java.util.List<File> downloaded=new ArrayList<>();File result=null;boolean complete=false;
        try{
            JSONObject info=extractor.extract(context,source,audioOnly,()->!cancelled&&!closed&&internetAccess.getAsBoolean());activity();check();
            if(previous[0]!=null&&!YouTubeExtractor.sameQuality(previous[0],info,audioOnly))throw new ImportFailure(ImportFailure.Reason.FORMAT,"The available format changed while refreshing. Retry the link to choose again.");previous[0]=info;
            JSONArray formats=info.optJSONArray("requested_formats");if(formats==null)formats=new JSONArray().put(info);
            if(formats.length()<1||formats.length()>2)throw new ImportFailure(ImportFailure.Reason.FORMAT,"YouTube returned unsupported media tracks.");
            long total=0;
            for(int i=0;i<formats.length();i++){
                JSONObject format=formats.getJSONObject(i);progressPhase=!format.optString("vcodec","none").equals("none")?"Downloading video":"Downloading audio";
                File file=youtubePart(context,format,info,MediaLimits.VIDEO_BYTES-total,progress);downloaded.add(file);total+=file.length();if(total>MediaLimits.VIDEO_BYTES)throw new IOException("This video exceeds the 2 GiB import limit.");
            }
            check();networkFinished.run(); // Kill extractor, close sockets and disable the gate before local muxing.
            if(cancelled)throw new CancellationException();
            if(downloaded.size()==1){result=downloaded.get(0);complete=true;return result;}
            if(context.getCacheDir().getUsableSpace()<total+48L*1024*1024)throw new ImportFailure(ImportFailure.Reason.STORAGE,"Not enough free storage to combine the video and audio.");
            File folder=new File(context.getCacheDir(),"link-imports");result=new File(folder,UUID.randomUUID()+".media");
            java.util.concurrent.CountDownLatch muxDone=new java.util.concurrent.CountDownLatch(1);com.arthenica.ffmpegkit.FFmpegSession session=com.arthenica.ffmpegkit.FFmpegKit.executeWithArgumentsAsync(new String[]{"-hide_banner","-nostdin","-y","-loglevel","error","-protocol_whitelist","file,pipe","-i",downloaded.get(0).getAbsolutePath(),"-protocol_whitelist","file,pipe","-i",downloaded.get(1).getAbsolutePath(),"-map","0:v:0","-map","1:a:0","-c","copy","-movflags","+faststart","-f","mp4",result.getAbsolutePath()},finished->muxDone.countDown());youtubeMux=session;
            long lastGrowth=System.nanoTime(),lastBytes=0;while(!muxDone.await(200,TimeUnit.MILLISECONDS)){if(cancelled)com.arthenica.ffmpegkit.FFmpegKit.cancel(session.getSessionId());long bytes=result.length();if(bytes!=lastBytes){lastBytes=bytes;lastGrowth=System.nanoTime();}if(System.nanoTime()-lastGrowth>TimeUnit.SECONDS.toNanos(120)){com.arthenica.ffmpegkit.FFmpegKit.cancel(session.getSessionId());throw new ImportFailure(ImportFailure.Reason.PROCESSING,"Combining the media stopped making progress. Retry with more free storage.");}}youtubeMux=null;
            if(cancelled)throw new CancellationException();if(!com.arthenica.ffmpegkit.ReturnCode.isSuccess(session.getReturnCode())||result.length()==0)throw new ImportFailure(ImportFailure.Reason.PROCESSING,"Could not combine the video and audio. Retry with more free storage.");
            complete=true;return result;
        }finally{youtubeMux=null;extractor.close();youtube=null;for(File file:downloaded)if(!complete||!file.equals(result))file.delete();if(!complete&&result!=null)result.delete();}
    }
    static String mediaType(File file)throws IOException {
        byte[] h=new byte[32];int n;try(InputStream in=new FileInputStream(file)){n=in.read(h);}return mediaType(h,n);
    }
    static String mediaType(byte[] h,int n)throws IOException {
        if(n>=8&&(h[0]&255)==137&&h[1]==80&&h[2]==78&&h[3]==71&&h[4]==13&&h[5]==10&&h[6]==26&&h[7]==10)return "image/png";
        if(n>=3&&(h[0]&255)==255&&(h[1]&255)==216&&(h[2]&255)==255)return "image/jpeg";
        String ascii=new String(h,0,Math.max(0,n),StandardCharsets.US_ASCII);
        if(n>=10&&(ascii.startsWith("GIF87a")||ascii.startsWith("GIF89a"))){int w=(h[6]&255)|((h[7]&255)<<8),height=(h[8]&255)|((h[9]&255)<<8);if(w<1||height<1||(long)w*height>20000000)throw new IllegalArgumentException("The GIF dimensions are too large.");return "image/gif";}
        if(n>=12&&ascii.startsWith("RIFF")&&ascii.substring(8,12).equals("WEBP"))return "image/webp";
        if(n>=12&&ascii.substring(4,8).equals("ftyp"))return "video/mp4";
        if(n>=4&&(h[0]&255)==26&&(h[1]&255)==69&&(h[2]&255)==223&&(h[3]&255)==163)return "video/webm";
        throw new IllegalArgumentException("The downloaded file is not a supported image, GIF or video.");
    }
    static void cleanup(Context context){File folder=new File(context.getCacheDir(),"link-imports");File[] files=folder.listFiles();if(files!=null)for(File file:files)if(file.isFile()&&System.currentTimeMillis()-file.lastModified()>86400000L&&file.getName().matches("[0-9a-f-]{36}\\.(media|audio)"))file.delete();}
}
