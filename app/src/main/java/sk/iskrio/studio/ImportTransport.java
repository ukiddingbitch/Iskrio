package sk.iskrio.studio;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.regex.*;

/** Pure bounded transport decisions, shared by live requests and deterministic tests. */
final class ImportTransport {
 static boolean retryable(int code){return code==408||code==500||code==502||code==503||code==504;}
 static long delayMillis(int attempt,String retryAfter,long nowMillis){
  long fallback=400L*(1L<<Math.max(0,Math.min(2,attempt)));if(retryAfter==null||retryAfter.trim().isEmpty())return fallback;
  String value=retryAfter.trim();long wait;
  try{wait=Math.multiplyExact(Long.parseLong(value),1000L);}catch(Exception notSeconds){try{wait=ZonedDateTime.parse(value,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()-nowMillis;}catch(Exception invalid){return fallback;}}
  if(wait>5000)return -1;return Math.max(fallback,Math.max(0,wait));
 }
 static long completeLength(int status,String range,long length)throws ImportFailure {
  if(status!=206&&range==null)return length;
  if(range==null)throw incomplete();Matcher m=Pattern.compile("bytes 0-([0-9]+)/([0-9]+)").matcher(range);
  try{if(!m.matches())throw incomplete();long last=Long.parseLong(m.group(1)),total=Long.parseLong(m.group(2));if(total<=0||last!=total-1||length>=0&&length!=total)throw incomplete();return total;}catch(NumberFormatException e){throw incomplete();}
 }
 private static ImportFailure incomplete(){return new ImportFailure(ImportFailure.Reason.INCOMPLETE,"The server returned only part of the media. Retry the original link.");}
 static boolean expired(String value,long nowSeconds){try{if(value==null)return false;long time=Long.parseLong(value);return time>0&&time<=nowSeconds+5;}catch(NumberFormatException e){return false;}}
 static boolean refresh(ImportFailure failure){return failure.reason==ImportFailure.Reason.EXPIRED||failure.reason==ImportFailure.Reason.BLOCKED&&(failure.host.equals("googlevideo.com")||failure.host.endsWith(".googlevideo.com"));}
 private ImportTransport(){}
}
