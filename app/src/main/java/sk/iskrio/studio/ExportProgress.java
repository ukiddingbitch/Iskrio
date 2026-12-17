package sk.iskrio.studio;

import java.util.function.IntConsumer;

/** Serializes worker/statistics notifications and reports actual encoded timeline time. */
final class ExportProgress implements IntConsumer {
 private final IntConsumer target;private int last=-1;
 ExportProgress(IntConsumer target){this.target=target;}
 @Override public synchronized void accept(int value){int bounded=Math.max(0,Math.min(100,value));if(bounded>last){last=bounded;target.accept(bounded);}}
 static int time(int start,int end,double timeMs,double durationMs){
  if(!Double.isFinite(timeMs)||!Double.isFinite(durationMs)||durationMs<=0)return start;
  return Math.max(start,Math.min(end-1,start+(int)((end-start)*Math.max(0,timeMs)/durationMs)));
 }
}
