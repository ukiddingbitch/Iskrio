package sk.iskrio.studio;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

/** A short-lived CONNECT-only guard for yt-dlp metadata. TLS remains end-to-end verified. */
final class ExtractorProxy implements AutoCloseable {
 private final ServerSocket server;
 private final Set<Socket> sockets=ConcurrentHashMap.newKeySet();
 private final ExecutorService pool=Executors.newCachedThreadPool();
 private final Semaphore slots=new Semaphore(8);
 private final BooleanSupplier allowed;
 private volatile boolean closed;
 private volatile long lastActivity=System.nanoTime();
 long idleMillis(){return TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-lastActivity);}
 ExtractorProxy(BooleanSupplier allowed)throws IOException {this.allowed=allowed;server=new ServerSocket(0,8,InetAddress.getByName("127.0.0.1"));pool.execute(()->{while(!closed){try{Socket local=server.accept();sockets.add(local);if(!slots.tryAcquire()){sockets.remove(local);local.close();continue;}pool.execute(()->{try{tunnel(local);}finally{slots.release();sockets.remove(local);try{local.close();}catch(IOException ignored){}}});}catch(Exception e){if(!closed)close();}}});}
 String url(){return "http://127.0.0.1:"+server.getLocalPort();}
 static boolean permittedHost(String h){return h.equals("youtube.com")||h.endsWith(".youtube.com")||h.equals("youtu.be")||h.endsWith(".googlevideo.com")||h.equals("googlevideo.com")||h.endsWith(".ytimg.com")||h.equals("ytimg.com")||h.equals("youtubei.googleapis.com");}
 private void check()throws IOException {if(closed||!allowed.getAsBoolean())throw new IOException("Import cancelled.");}
 private String line(InputStream in)throws IOException {ByteArrayOutputStream out=new ByteArrayOutputStream();int n;while((n=in.read())!=-1){if(n==10)break;if(out.size()>=4096)throw new IOException("Proxy request too large.");if(n!=13)out.write(n);}return out.toString(StandardCharsets.US_ASCII.name());}
 private void tunnel(Socket local){Socket remote=null;try{
  check();local.setSoTimeout(15000);InputStream in=local.getInputStream();String[] request=line(in).split(" ");if(request.length!=3||!request[0].equals("CONNECT"))throw new IOException("Only HTTPS is supported.");
  String authority=request[1];int colon=authority.lastIndexOf(':');if(colon<1||!authority.substring(colon+1).equals("443"))throw new IOException("Only HTTPS port 443 is supported.");String host=authority.substring(0,colon).toLowerCase(Locale.ROOT);if(!permittedHost(host))throw new IOException("Unexpected extractor host.");
  int count=0;while(!line(in).isEmpty())if(++count>40)throw new IOException("Too many headers.");
  check();List<InetAddress> addresses=SafeUrlPolicy.resolve(host);check();remote=new Socket();sockets.add(remote);remote.connect(new InetSocketAddress(addresses.get(0),443),15000);remote.setSoTimeout(20000);
  OutputStream clientOut=local.getOutputStream();clientOut.write("HTTP/1.1 200 Connection Established\r\n\r\n".getBytes(StandardCharsets.US_ASCII));clientOut.flush();
  Socket upstream=remote;Future<?> back=pool.submit(()->{try{copy(upstream.getInputStream(),clientOut);}catch(IOException ignored){}finally{try{local.close();}catch(IOException ignored){}}});
  try{copy(in,remote.getOutputStream());}finally{back.cancel(true);}
 }catch(Exception ignored){}finally{if(remote!=null){sockets.remove(remote);try{remote.close();}catch(IOException ignored){}}}}
 private void copy(InputStream in,OutputStream out)throws IOException {byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1){check();lastActivity=System.nanoTime();out.write(b,0,n);out.flush();}}
 @Override public void close(){closed=true;try{server.close();}catch(IOException ignored){}for(Socket socket:sockets)try{socket.close();}catch(IOException ignored){}sockets.clear();pool.shutdownNow();}
}
