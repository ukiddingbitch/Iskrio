package sk.iskrio.studio;

import android.content.Context;
import android.graphics.*;
import androidx.exifinterface.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import com.googlecode.tesseract.android.TessBaseAPI;
import java.io.*;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicBoolean;

/** Bundled OCR: no networking, telemetry, URI persistence or photo history. */
final class OcrEngine {
    private static final int MAX_BYTES=40*1024*1024;
    private final AtomicBoolean cancelled=new AtomicBoolean();
    private TessBaseAPI active;
    void reset(){cancelled.set(false);}
    synchronized void cancel(){cancelled.set(true);if(active!=null)active.stop();}
    private void check(){if(cancelled.get())throw new CancellationException();}

    static final String[] PROFILES={"Latin","Vietnamese","Cyrillic","Greek","Arabic","Hebrew","Devanagari","HanS","Japanese","Hangul"};
    static String profile(String value){for(String p:new String[]{"CzechBest","GermanBest","PolishBest"})if(p.equals(value))return p;for(String p:PROFILES)if(p.equals(value))return p;return "Auto";}
    static final class Result {final String text,image;final int confidence,uncertain;Result(String text,String image,int confidence,int uncertain){this.text=text;this.image=image;this.confidence=confidence;this.uncertain=uncertain;}}
    private static final class Word {String text;Rect rect;int confidence,start,length;Word(String t,Rect r,int c,int s){text=t;rect=r;confidence=c;start=s;length=t.length();}}
    private static final class Candidate {String text;int confidence,uncertain;java.util.List<Word> words=new java.util.ArrayList<>();double score(){return confidence+Math.min(15,Math.log(text.length()+1)*3)-Math.min(15,uncertain*3);}}
    String recognize(Context context,Uri uri)throws IOException {return recognizeImage(context,uri,image->{},"Auto").text;}
    Result recognizeImage(Context context,Uri uri,java.util.function.Consumer<String> onImage)throws IOException{return recognizeImage(context,uri,onImage,"Auto");}
    Result recognizeImage(Context context,Uri uri,java.util.function.Consumer<String> onImage,String requested)throws IOException {
        Bitmap bitmap=null;TessBaseAPI tess=null;File temporary=null;java.util.List<Bitmap> owned=new java.util.ArrayList<>();
        try{
            check();File source;
            if("file".equals(uri.getScheme())){source=new File(uri.getPath());if(source.length()>MAX_BYTES)throw new IOException("Choose an image smaller than 40 MB.");}
            else {temporary=File.createTempFile("ocr-source-",".image",context.getCacheDir());source=temporary;try(InputStream in=context.getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(source)){if(in==null)throw new IOException("Could not open this photo.");byte[] buffer=new byte[32768];long bytes=0;int n;while((n=in.read(buffer))!=-1){check();bytes+=n;if(bytes>MAX_BYTES)throw new IOException("Choose an image smaller than 40 MB.");out.write(buffer,0,n);}}}
            bitmap=decode(source);check();String image=preview(bitmap);onImage.accept(image);check();
            File oldData=new File(context.getFilesDir(),"ocr-v1/tessdata");for(String name:new String[]{"eng.traineddata","slk.traineddata"})new File(oldData,name).delete();oldData.delete();new File(context.getFilesDir(),"ocr-v1").delete();
            String selected=profile(requested),languages=selected.equals("Auto")?("LatinFast"+String.join("+",PROFILES).substring("Latin".length())):selected.equals("Latin")||selected.endsWith("Best")?selected:selected+"+LatinFast";
            File dataRoot=new File(context.getFilesDir(),"ocr-v2"),data=new File(dataRoot,"tessdata");if(!data.isDirectory()&&!data.mkdirs())throw new IOException("Not enough storage to prepare text recognition.");
            for(String language:(selected.equals("Auto")?languages+"+Latin":languages).split("\\+"))prepareModel(context,data,language);
            tess=new TessBaseAPI();java.util.Map<String,String> config=new java.util.HashMap<>();for(String key:new String[]{"load_system_dawg","load_freq_dawg","load_unambig_dawg","load_punc_dawg","load_number_dawg","tessedit_enable_dict_correction","tessedit_enable_bigram_correction"})config.put(key,"0");config.put("preserve_interword_spaces","1");if(!tess.init(dataRoot.getAbsolutePath(),languages,TessBaseAPI.OEM_LSTM_ONLY,config))throw new IOException("Text recognition could not start.");
            Candidate best=pass(tess,bitmap,TessBaseAPI.PageSegMode.PSM_AUTO);
            if(best.text.isBlank()||best.confidence<55){Candidate other=pass(tess,bitmap,TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT);if(other.score()>best.score())best=other;}
            Bitmap chosen=bitmap;
            if(best.confidence<70||best.text.length()<3){for(int angle:new int[]{180,90,270}){check();Bitmap rotated=OcrImageProcessor.rotate(bitmap,angle);owned.add(rotated);Candidate other=pass(tess,rotated,TessBaseAPI.PageSegMode.PSM_AUTO);if(other.score()>best.score()+3){if(chosen!=bitmap)chosen.recycle();chosen=rotated;best=other;}else rotated.recycle();if(best.confidence>=85&&best.text.length()>4)break;}}
            if(selected.equals("Auto")){
                String detected=detectedProfile(best.text);
                if(detected!=null){
                    boolean latin=detected.equals("Latin")||detected.equals("Vietnamese");String focusedLanguage=latin?"Latin":detected+"+LatinFast";
                    check();tess.recycle();tess=new TessBaseAPI();
                    if(!tess.init(dataRoot.getAbsolutePath(),focusedLanguage,TessBaseAPI.OEM_LSTM_ONLY,config))throw new IOException("Text recognition could not start.");
                    Candidate focused=pass(tess,chosen,TessBaseAPI.PageSegMode.PSM_AUTO);if(!focused.text.isBlank())best=focused;
                    // Script confidence is not calibrated across models. Central-European letters
                    // from the precise Latin pass outweigh a coarse Vietnamese accent guess.
                    if(detected.equals("Vietnamese")&&!centralEuropean(best.text)){
                        check();tess.recycle();tess=new TessBaseAPI();
                        if(!tess.init(dataRoot.getAbsolutePath(),"Vietnamese+LatinFast",TessBaseAPI.OEM_LSTM_ONLY,config))throw new IOException("Text recognition could not start.");
                        Candidate alternative=pass(tess,chosen,TessBaseAPI.PageSegMode.PSM_AUTO);if(!alternative.text.isBlank())best=alternative;
                    }
                }
                String precise=OcrModelSelection.precision(best.text);
                if(precise!=null){
                    check();tess.recycle();prepareModel(context,data,precise);tess=new TessBaseAPI();
                    if(!tess.init(dataRoot.getAbsolutePath(),precise,TessBaseAPI.OEM_LSTM_ONLY,config))throw new IOException("Text recognition could not start.");
                    Candidate focused=pass(tess,chosen,TessBaseAPI.PageSegMode.PSM_AUTO);
                    if(!focused.text.isBlank())best=focused;
                }
            }
            OcrImageProcessor.Stats stats=OcrImageProcessor.analyze(chosen);
            if(Math.abs(stats.skew)>=1){Bitmap fixed=OcrImageProcessor.rotate(chosen,stats.skew);owned.add(fixed);Candidate other=pass(tess,fixed,TessBaseAPI.PageSegMode.PSM_AUTO);if(other.score()>best.score()+1){if(chosen!=bitmap)chosen.recycle();chosen=fixed;best=other;}else fixed.recycle();}
            if(best.confidence<85&&stats.high-stats.low>8&&stats.high-stats.low<110){Bitmap fixed=OcrImageProcessor.contrast(chosen,stats);owned.add(fixed);if(fixed!=null){Candidate other=pass(tess,fixed,TessBaseAPI.PageSegMode.PSM_AUTO);if(other.score()>best.score()+1){if(chosen!=bitmap)chosen.recycle();chosen=fixed;best=other;}else fixed.recycle();}}
            if(best.confidence<70&&stats.blur<50&&stats.ink>.005){Bitmap fixed=OcrImageProcessor.sharpen(chosen);owned.add(fixed);Candidate other=pass(tess,fixed,TessBaseAPI.PageSegMode.PSM_AUTO);if(other.score()>best.score()+2){if(chosen!=bitmap)chosen.recycle();chosen=fixed;best=other;}else fixed.recycle();}
            if(best.confidence<80){Bitmap fixed=OcrImageProcessor.perspective(chosen);owned.add(fixed);if(fixed!=null){Candidate other=pass(tess,fixed,TessBaseAPI.PageSegMode.PSM_AUTO);if(other.score()>best.score()+3){if(chosen!=bitmap)chosen.recycle();chosen=fixed;best=other;}else fixed.recycle();}}
            // Re-read a bounded number of unclear small regions from pixels, preserving the existing whitespace/layout.
            String result=best.text;int retried=0;java.util.List<Word> edits=new java.util.ArrayList<>();for(Word word:best.words){if(word.confidence>=65||word.text.isBlank()||word.rect.height()>80||word.rect.width()<3||retried++>=4)continue;Rect rect=new Rect(word.rect);rect.inset(-5,-5);if(!rect.intersect(0,0,chosen.getWidth(),chosen.getHeight())||(long)rect.width()*rect.height()>200000)continue;Bitmap crop=Bitmap.createBitmap(chosen,rect.left,rect.top,rect.width(),rect.height());Bitmap enlarged=Bitmap.createScaledBitmap(crop,crop.getWidth()*2,crop.getHeight()*2,true);owned.add(crop);owned.add(enlarged);Candidate other=pass(tess,enlarged,TessBaseAPI.PageSegMode.PSM_SINGLE_WORD);enlarged.recycle();if(crop!=chosen)crop.recycle();if(other.confidence>word.confidence+15&&!other.text.contains("\n")&&other.text.length()<=word.text.length()+3&&!other.text.isBlank()){word.text=other.text;edits.add(word);}}
            edits.sort((a,b)->Integer.compare(b.start,a.start));for(Word word:edits){int end=word.start+word.length;if(word.start>=0&&end<=result.length())result=result.substring(0,word.start)+word.text+result.substring(end);}
            if(chosen!=bitmap)chosen.recycle();check();return new Result(result.substring(0,Math.min(100000,result.length())),image,best.confidence,best.uncertain);
        }finally{synchronized(this){active=null;if(tess!=null)tess.recycle();}for(Bitmap ownedBitmap:owned)if(ownedBitmap!=null&&ownedBitmap!=bitmap&&!ownedBitmap.isRecycled())ownedBitmap.recycle();if(bitmap!=null)bitmap.recycle();if(temporary!=null)temporary.delete();}
    }
    private void prepareModel(Context context,File data,String language)throws IOException {
        check();File model=new File(data,language+".traineddata");
        try(android.content.res.AssetFileDescriptor asset=context.getAssets().openFd("ocr/"+language+".traineddata")){if(model.length()==asset.getLength())return;}
        File temp=File.createTempFile(language+"-",".tmp",data);
        try(InputStream in=context.getAssets().open("ocr/"+language+".traineddata");OutputStream out=new FileOutputStream(temp)){byte[] buffer=new byte[32768];int n;while((n=in.read(buffer))!=-1){check();out.write(buffer,0,n);}}catch(Throwable e){temp.delete();throw e;}
        if(!temp.renameTo(model)){temp.delete();throw new IOException("Could not prepare text recognition.");}
    }
    private static boolean centralEuropean(String text){for(int i=0;i<text.length();i++)if("čćďěľĺłńňřŕśšťůźżžČĆĎĚĽĹŁŃŇŘŔŚŠŤŮŹŻŽ".indexOf(text.charAt(i))>=0)return true;return false;}
    private static String detectedProfile(String text){
        int[] counts=new int[10];boolean vietnamese=false;
        for(int at=0;at<text.length();){int cp=text.codePointAt(at);at+=Character.charCount(cp);if(cp>=0x1ea0&&cp<=0x1ef9||cp==0x1a0||cp==0x1a1||cp==0x1af||cp==0x1b0)vietnamese=true;
            switch(Character.UnicodeScript.of(cp)){
                case LATIN:counts[0]++;break;case CYRILLIC:counts[2]++;break;case GREEK:counts[3]++;break;case ARABIC:counts[4]++;break;case HEBREW:counts[5]++;break;case DEVANAGARI:counts[6]++;break;case HAN:counts[7]++;break;case HIRAGANA:case KATAKANA:counts[8]+=2;break;case HANGUL:counts[9]++;break;default:break;
            }
        }
        if(counts[8]>0&&counts[7]>0)return "Japanese";
        int winner=0;for(int n=1;n<counts.length;n++)if(counts[n]>counts[winner])winner=n;
        if(counts[winner]==0)return null;return winner==0&&vietnamese?"Vietnamese":PROFILES[winner];
    }
    private Candidate pass(TessBaseAPI tess,Bitmap bitmap,int mode){check();tess.setPageSegMode(mode);tess.setImage(bitmap);synchronized(this){check();active=tess;}try{tess.getHOCRText(0);}finally{synchronized(this){active=null;}}check();Candidate result=new Candidate();String text=tess.getUTF8Text();result.text=text==null?"":text.strip();result.confidence=tess.meanConfidence();com.googlecode.tesseract.android.ResultIterator it=tess.getResultIterator();if(it!=null)try{it.begin();int offset=0;do{String word=it.getUTF8Text(TessBaseAPI.PageIteratorLevel.RIL_WORD);if(word==null||word.isBlank())continue;word=word.strip();int start=result.text.indexOf(word,offset),confidence=(int)it.confidence(TessBaseAPI.PageIteratorLevel.RIL_WORD);Rect rect=it.getBoundingRect(TessBaseAPI.PageIteratorLevel.RIL_WORD);if(confidence<65)result.uncertain++;if(start>=0&&rect!=null){result.words.add(new Word(word,rect,confidence,start));offset=start+word.length();}}while(it.next(TessBaseAPI.PageIteratorLevel.RIL_WORD));}finally{it.delete();}if(result.text.isBlank()&&mode==TessBaseAPI.PageSegMode.PSM_AUTO)return pass(tess,bitmap,TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT);return result;}
    private String preview(Bitmap source)throws IOException {
        double scale=Math.min(1,1600d/Math.max(source.getWidth(),source.getHeight()));
        Bitmap image=Bitmap.createBitmap(Math.max(1,(int)(source.getWidth()*scale)),Math.max(1,(int)(source.getHeight()*scale)),Bitmap.Config.ARGB_8888);
        try{
            Canvas canvas=new Canvas(image);canvas.drawColor(Color.WHITE);canvas.drawBitmap(source,null,new Rect(0,0,image.getWidth(),image.getHeight()),new Paint(Paint.FILTER_BITMAP_FLAG));
            for(int quality=88;quality>=40;quality-=12){check();ByteArrayOutputStream out=new ByteArrayOutputStream();if(!image.compress(Bitmap.CompressFormat.JPEG,quality,out))throw new IOException("Could not prepare the photo preview.");if(out.size()<=700*1024)return "data:image/jpeg;base64,"+android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);}
            Bitmap smaller=Bitmap.createScaledBitmap(image,Math.max(1,image.getWidth()/2),Math.max(1,image.getHeight()/2),true);try{ByteArrayOutputStream out=new ByteArrayOutputStream();smaller.compress(Bitmap.CompressFormat.JPEG,70,out);return "data:image/jpeg;base64,"+android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);}finally{smaller.recycle();}
        }finally{image.recycle();}
    }
    static Bitmap decode(File source)throws IOException {
        BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(source.getAbsolutePath(),bounds);
        if(bounds.outWidth<=0||bounds.outHeight<=0)throw new IOException("This file is not a supported image.");
        if(Build.VERSION.SDK_INT>=28){return ImageDecoder.decodeBitmap(ImageDecoder.createSource(source),(decoder,info,input)->{
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            int w=info.getSize().getWidth(),h=info.getSize().getHeight();double scale=Math.min(1,Math.min(4096d/Math.max(w,h),Math.sqrt(Math.min(12000000d,Runtime.getRuntime().maxMemory()/16d)/((double)w*h))));
            decoder.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
        });}
        int sample=1;while(Math.max(bounds.outWidth,bounds.outHeight)/sample>4096||(double)bounds.outWidth*bounds.outHeight/sample/sample>Math.min(12000000d,Runtime.getRuntime().maxMemory()/16d))sample*=2;
        bounds.inJustDecodeBounds=false;bounds.inSampleSize=sample;bounds.inPreferredConfig=Bitmap.Config.ARGB_8888;
        Bitmap bitmap=BitmapFactory.decodeFile(source.getAbsolutePath(),bounds);
        if(bitmap==null)throw new IOException("Could not decode this photo.");
        int orientation=ExifInterface.ORIENTATION_NORMAL;
        try{orientation=new ExifInterface(source).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL);}catch(IOException ignored){}
        Matrix matrix=new Matrix();
        switch(orientation){
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:matrix.setScale(-1,1);break;
            case ExifInterface.ORIENTATION_ROTATE_180:matrix.setRotate(180);break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:matrix.setScale(1,-1);break;
            case ExifInterface.ORIENTATION_TRANSPOSE:matrix.setRotate(90);matrix.postScale(-1,1);break;
            case ExifInterface.ORIENTATION_ROTATE_90:matrix.setRotate(90);break;
            case ExifInterface.ORIENTATION_TRANSVERSE:matrix.setRotate(270);matrix.postScale(-1,1);break;
            case ExifInterface.ORIENTATION_ROTATE_270:matrix.setRotate(270);break;
            default:break;
        }
        if(!matrix.isIdentity()){Bitmap rotated=Bitmap.createBitmap(bitmap,0,0,bitmap.getWidth(),bitmap.getHeight(),matrix,true);if(rotated!=bitmap)bitmap.recycle();bitmap=rotated;}
        return bitmap;
    }
}
