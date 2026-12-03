package sk.iskrio.studio;

import okhttp3.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.IntConsumer;

/** Bounded parallel ranges; each request still goes through the importer's guarded HTTPS client. */
final class RangeDownload {
    interface Source { Response open(long start,long end)throws Exception; }
    static void remaining(File file,long completed,long size,String initialTag,Source source,Runnable guard,Runnable activity,Runnable cancelCalls,IntConsumer progress)throws Exception {
        AtomicLong next=new AtomicLong(completed),received=new AtomicLong(completed);
        AtomicBoolean abort=new AtomicBoolean();AtomicReference<Throwable> failure=new AtomicReference<>();
        AtomicReference<String> tag=new AtomicReference<>(initialTag);Object progressLock=new Object();int[] shown={(int)(completed*100/size)};
        ExecutorService pool=Executors.newFixedThreadPool(3);List<Future<?>> workers=new ArrayList<>();
        try {
            for(int worker=0;worker<3;worker++)workers.add(pool.submit(()->{
                try(RandomAccessFile out=new RandomAccessFile(file,"rw")) {
                    while(!abort.get()) {
                        guard.run();long start=next.getAndAdd(4L*1024*1024);if(start>=size)return null;
                        long end=Math.min(size-1,start+4L*1024*1024-1),at=start;int retries=0;
                        while(at<=end&&!abort.get()) {
                            guard.run();
                            try(Response response=source.open(at,end)) {
                                if(response.code()!=206)throw new ImportFailure(ImportFailure.Reason.SOURCE,"The media server stopped supporting ranged download.");
                                String range=response.header("Content-Range");long actual=LinkImporter.rangeSize(range,at,(int)(end-at+1));
                                if(actual!=size)throw new ImportFailure(ImportFailure.Reason.SOURCE,"The media changed during download. Retry the link.");
                                String current=response.header("ETag"),expected=tag.get();if(expected==null&&current!=null){tag.compareAndSet(null,current);expected=tag.get();}
                                if(current!=null&&expected!=null&&!current.equals(expected))throw new ImportFailure(ImportFailure.Reason.SOURCE,"The media changed during download. Retry the link.");
                                long responseEnd=Long.parseLong(range.substring(range.indexOf('-')+1,range.indexOf('/')));
                                if(response.body()==null)throw new EOFException("Empty media range.");
                                try(InputStream in=response.body().byteStream()) {
                                    out.seek(at);byte[] buffer=new byte[65536];int n;
                                    while((n=in.read(buffer))!=-1) {
                                        guard.run();if(abort.get())throw new CancellationException();activity.run();
                                        if(at+n>responseEnd+1)throw new ImportFailure(ImportFailure.Reason.SOURCE,"The media server returned an invalid range.");
                                        out.write(buffer,0,n);at+=n;long bytes=received.addAndGet(n);
                                        synchronized(progressLock){int percent=(int)Math.min(99,bytes*100/size);if(percent>shown[0]){shown[0]=percent;progress.accept(percent);}}
                                    }
                                    if(at!=responseEnd+1)throw new EOFException("Incomplete media range.");
                                }
                                retries=0;
                            } catch(IOException e) {
                                if(e instanceof ImportFailure||++retries>2)throw e;
                                guard.run();Thread.sleep(200L*retries);
                            }
                        }
                    }
                    return null;
                } catch(Throwable e) {failure.compareAndSet(null,e);abort.set(true);cancelCalls.run();throw e;}
            }));
            for(Future<?> worker:workers)try{worker.get();}catch(ExecutionException e){Throwable cause=failure.get();if(cause==null)cause=e.getCause();if(cause instanceof Exception)throw(Exception)cause;throw new IOException("Ranged download failed.",cause);}
            guard.run();if(received.get()!=size)throw new ImportFailure(ImportFailure.Reason.INCOMPLETE,"The download is incomplete. Retry the link.");
        } finally {abort.set(true);for(Future<?> worker:workers)if(!worker.isDone())worker.cancel(true);pool.shutdownNow();}
    }
    private RangeDownload(){}
}
