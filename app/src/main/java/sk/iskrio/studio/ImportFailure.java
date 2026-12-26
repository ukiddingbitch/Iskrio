package sk.iskrio.studio;

import java.io.*;
import java.net.*;
import java.util.Locale;

/** Stable user-safe categories. Diagnostics never contain URLs, tokens or response bodies. */
final class ImportFailure extends IOException {
 enum Reason { NETWORK,TIMEOUT,STORAGE,LIMIT,PRIVATE,AUTH,UNAVAILABLE,GEO,RATE_LIMIT,BLOCKED,UNSUPPORTED,EXTRACTION,DOWNLOAD,FORMAT,SOURCE,EXPIRED,INCOMPLETE,PROCESSING,UNKNOWN }
 final Reason reason;final int httpStatus;final String host,stage;
 ImportFailure(Reason reason,String message){this(reason,message,0,"","import");}
 ImportFailure(Reason reason,String message,int status,String host,String stage){super(message);this.reason=reason;this.httpStatus=status;this.host=host!=null&&host.matches("[A-Za-z0-9.-]{1,253}")?host:"";this.stage=stage;}
 static ImportFailure http(int status,String host,String stage){
  Reason reason;String message;
  switch(status){
   case 401:reason=Reason.AUTH;message="This source requires authentication. Try a public media link.";break;
   case 403:reason=Reason.BLOCKED;message="The source blocked this request. Try again later or use a direct media link.";break;
   case 404:case 410:reason=Reason.UNAVAILABLE;message="This media is unavailable or has been removed.";break;
   case 429:reason=Reason.RATE_LIMIT;message="The source is limiting requests. Wait before trying again.";break;
   case 408:case 504:reason=Reason.TIMEOUT;message="The source stopped responding. Retry the import.";break;
   default:reason=Reason.SOURCE;message="The source returned HTTP "+status+". Try again later.";
  }
  return new ImportFailure(reason,message,status,host,stage);
 }
 private static boolean status(String text,int code){return java.util.regex.Pattern.compile("(?<![0-9])"+code+"(?![0-9])").matcher(text).find();}
 static ImportFailure youtube(String text){return extractor("YouTube",text);}
 static ImportFailure extractor(String platform,String text){
  String s=String.valueOf(text).toLowerCase(Locale.ROOT);Reason reason;String message;
  if(status(s,429)||s.contains("rate limit")||s.contains("rate-limit")||s.contains("too many requests")){reason=Reason.RATE_LIMIT;message=platform+" is limiting requests. Wait before trying again.";}
  else if(s.contains("not available in your country")||s.contains("geo-restrict")||s.contains("geo restrict")||s.contains("geographic")||s.contains("not available in your region")||s.contains("not made this video available in your country")||s.contains("not available from your location")||s.contains("blocked in your country")){reason=Reason.GEO;message="This media is not available in your region.";}
  else if(s.contains("private")||s.contains("protected account")||s.contains("protected tweet")){reason=Reason.PRIVATE;message="This media is private or restricted to an account.";}
  else if(s.contains("not a bot")||s.contains("captcha")||s.contains("challenge")||status(s,403)||s.contains("forbidden")){reason=Reason.BLOCKED;message=platform+" blocked the anonymous request or requires verification. Try again later.";}
  else if(s.contains("sign in")||s.contains("log in")||s.contains("login")||s.contains("authentication")||s.contains("not authorized")||s.contains("age-restricted")||status(s,401)){reason=Reason.AUTH;message=platform+" requires sign-in for this media. Try a public link.";}
  else if(s.contains("unsupported url")||s.contains("no suitable extractor")){reason=Reason.UNSUPPORTED;message="This link is not supported. Try a direct HTTPS media link.";}
  else if(s.contains("requested format")||s.contains("no video formats")){reason=Reason.FORMAT;message=platform+" did not provide a supported downloadable format.";}
  else if(s.contains("no video could be found")||s.contains("no video found")||s.contains("no downloadable media")){reason=Reason.FORMAT;message="No downloadable media was found for this post. Try a direct media link.";}
  else if(s.contains("not available")||s.contains("unavailable")||s.contains("removed")||s.contains("deleted")||s.contains("copyright")){reason=Reason.UNAVAILABLE;message="This media is unavailable or has been removed.";}
  else if(s.contains("timed out")||s.contains("timeout")){reason=Reason.TIMEOUT;message=platform+" stopped responding. Retry the import.";}
  else if(s.contains("resolve")||s.contains("network is unreachable")||s.contains("connection refused")||s.contains("connection reset")){reason=Reason.NETWORK;message="The source host could not be reached. Check the connection and retry.";}
  else {reason=Reason.EXTRACTION;message=platform+" could not read this media. The service may have changed. Try a direct link.";}
  return new ImportFailure(reason,message,0,platform.equals("X")?"x.com":"youtube.com","metadata");
 }
 static ImportFailure find(Throwable error){for(Throwable t=error;t!=null;t=t.getCause())if(t instanceof ImportFailure)return (ImportFailure)t;return null;}
 static Reason category(Throwable error){ImportFailure f=find(error);if(f!=null)return f.reason;for(Throwable t=error;t!=null;t=t.getCause()){if(t instanceof SocketTimeoutException||t instanceof InterruptedIOException)return Reason.TIMEOUT;if(t instanceof UnknownHostException||t instanceof ConnectException||t instanceof javax.net.ssl.SSLException)return Reason.NETWORK;if(t instanceof EOFException)return Reason.INCOMPLETE;String text=String.valueOf(t.getMessage()).toLowerCase(Locale.ROOT);if(text.contains("enospc")||text.contains("no space left"))return Reason.STORAGE;}if(error instanceof IllegalArgumentException)return Reason.FORMAT;if(error instanceof IOException)return Reason.DOWNLOAD;return Reason.UNKNOWN;}
 static String diagnostic(Throwable error){
  ImportFailure f=find(error);if(f!=null)return "category="+f.reason+" stage="+f.stage+" http="+f.httpStatus+" host="+f.host+(f.getSuppressed().length>0&&f.getSuppressed()[0] instanceof ImportFailure?" previousHttp="+((ImportFailure)f.getSuppressed()[0]).httpStatus:"");
  return "category="+category(error)+" type="+error.getClass().getSimpleName();
 }
 static String message(Throwable error){
  ImportFailure failure=find(error);if(failure!=null)return failure.getMessage();
  for(Throwable t=error;t!=null;t=t.getCause()){
   if(t instanceof SocketTimeoutException||t instanceof InterruptedIOException)return "The transfer stopped responding. Retry the import.";
   if(t instanceof UnknownHostException||t instanceof ConnectException)return "The source host could not be reached. Check the connection and retry.";
   if(t instanceof javax.net.ssl.SSLException)return "A secure connection could not be verified.";
   String s=String.valueOf(t.getMessage()).toLowerCase(Locale.ROOT);if(s.contains("enospc")||s.contains("no space left"))return "Not enough free storage. Free space and retry.";
  }
  if(error instanceof IllegalArgumentException)return error.getMessage();return "Could not import this media. Try another public or direct media link.";
 }
}
