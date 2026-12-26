package sk.iskrio.studio;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

/** Short-lived CONNECT-only metadata guard. TLS is verified end-to-end by the extractor. */
final class ExtractorProxy implements AutoCloseable {
 private final ServerSocket server;private final Set<Socket> sockets=ConcurrentHashMap.newKeySet();
 private final ExecutorService pool=Executors.newCachedThreadPool();private final Semaphore slots=new Semaphore(8);
 private final BooleanSupplier allowed;private final boolean twitter;
 private volatile boolean closed;private volatile long lastActivity=System.nanoTime();
 long idleMillis(){return TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-lastActivity);}
 int connectionCount(){return sockets.size();}
 ExtractorProxy(BooleanSupplier allowed)throws IOException {this(allowed,false);}
 ExtractorProxy(BooleanSupplier allowed,boolean twitter)throws IOException {
  this.allowed=allowed;this.twitter=twitter;server=new ServerSocket(0,8,InetAddress.getByName("127.0.0.1"));
  pool.execute(()->{while(!closed){Socket local=null;boolean acquired=false;try{
   local=server.accept();register(local);if(!slots.tryAcquire()){release(local);continue;}acquired=true;Socket accepted=local;
   pool.execute(()->{try{tunnel(accepted);}finally{slots.release();release(accepted);}});local=null;acquired=false;
  }catch(Exception e){if(local!=null)release(local);if(acquired)slots.release();if(!closed)close();}}});
 }
 String url(){return "http://127.0.0.1:"+server.getLocalPort();}
 static boolean permittedHost(String h){return permittedHost(h,false);}
 static boolean permittedHost(String h,boolean twitter){
  if(twitter)return h.equals("x.com")||h.endsWith(".x.com")||h.equals("twitter.com")||h.endsWith(".twitter.com")||h.equals("twimg.com")||h.endsWith(".twimg.com");
  return h.equals("youtube.com")||h.endsWith(".youtube.com")||h.equals("youtu.be")||h.equals("googlevideo.com")||h.endsWith(".googlevideo.com")||h.equals("ytimg.com")||h.endsWith(".ytimg.com")||h.equals("youtubei.googleapis.com");
 }
 private void check()throws IOException {if(closed||!allowed.getAsBoolean())throw new IOException("Import cancelled.");}
 private void register(Socket socket)throws IOException {sockets.add(socket);try{check();}catch(IOException e){release(socket);throw e;}}
 private void release(Socket socket){sockets.remove(socket);try{socket.close();}catch(IOException ignored){}}
 private String line(InputStream in)throws IOException {ByteArrayOutputStream out=new ByteArrayOutputStream();int n;while((n=in.read())!=-1){if(n==10)break;if(out.size()>=4096)throw new IOException("Proxy request too large.");if(n!=13)out.write(n);}return out.toString(StandardCharsets.US_ASCII.name());}
 private Socket connect(List<InetAddress> addresses)throws IOException {
  IOException failure=null;long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);
  for(InetAddress address:addresses){check();long remaining=TimeUnit.NANOSECONDS.toMillis(until-System.nanoTime());if(remaining<=0)break;Socket remote=new Socket();register(remote);try{remote.connect(new InetSocketAddress(address,443),(int)Math.max(1,Math.min(5000,remaining)));check();remote.setSoTimeout(20000);return remote;}catch(IOException e){failure=e;release(remote);}}
  throw failure==null?new SocketTimeoutException("Source connection timed out."):failure;
 }
 private void tunnel(Socket local){Socket remote=null;try{
  check();local.setSoTimeout(15000);InputStream in=local.getInputStream();String[] request=line(in).split(" ");if(request.length!=3||!request[0].equals("CONNECT"))throw new IOException("Only HTTPS is supported.");
  String authority=request[1];int colon=authority.lastIndexOf(':');if(colon<1||!authority.substring(colon+1).equals("443"))throw new IOException("Only HTTPS port 443 is supported.");String host=authority.substring(0,colon).toLowerCase(Locale.ROOT);if(!permittedHost(host,twitter))throw new IOException("Unexpected extractor host.");
  int count=0;while(!line(in).isEmpty())if(++count>40)throw new IOException("Too many headers.");
  check();List<InetAddress> addresses=SafeUrlPolicy.resolve(host);check();remote=connect(addresses);
  OutputStream clientOut=local.getOutputStream();clientOut.write("HTTP/1.1 200 Connection Established\r\n\r\n".getBytes(StandardCharsets.US_ASCII));clientOut.flush();
  Socket upstream=remote;Future<?> back=pool.submit(()->{try{copy(upstream.getInputStream(),clientOut);}catch(IOException ignored){}finally{release(local);}});
  try{copy(in,remote.getOutputStream());}finally{back.cancel(true);}
 }catch(Exception ignored){}finally{if(remote!=null)release(remote);}}
 private void copy(InputStream in,OutputStream out)throws IOException {byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1){check();lastActivity=System.nanoTime();out.write(b,0,n);out.flush();}}
 @Override public void close(){closed=true;try{server.close();}catch(IOException ignored){}for(Socket socket:sockets)release(socket);pool.shutdownNow();}
}
