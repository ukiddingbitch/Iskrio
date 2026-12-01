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

    static final class Result {final String text,image;Result(String text,String image){this.text=text;this.image=image;}}
    String recognize(Context context,Uri uri)throws IOException {return recognizeImage(context,uri,image->{}).text;}
    Result recognizeImage(Context context,Uri uri,java.util.function.Consumer<String> onImage)throws IOException {
        Bitmap bitmap=null;
        TessBaseAPI tess=null;
        try{
            check();byte[] bytes;
            try(InputStream in=context.getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){
                if(in==null)throw new IOException("Could not open this photo.");
                byte[] buffer=new byte[32768];int n;
                while((n=in.read(buffer))!=-1){check();if(out.size()+n>MAX_BYTES)throw new IOException("Choose an image smaller than 40 MB.");out.write(buffer,0,n);}bytes=out.toByteArray();
            }
            bitmap=decode(bytes);check();String preview=preview(bitmap);onImage.accept(preview);check();
            File dataRoot=new File(context.getFilesDir(),"ocr-v1"),data=new File(dataRoot,"tessdata");
            if(!data.isDirectory()&&!data.mkdirs())throw new IOException("Not enough storage to prepare text recognition.");
            for(String language:new String[]{"eng","slk"}){
                check();File model=new File(data,language+".traineddata");
                try(android.content.res.AssetFileDescriptor asset=context.getAssets().openFd("ocr/"+language+".traineddata")){
                    if(model.length()==asset.getLength())continue;
                }
                File temp=File.createTempFile(language+"-",".tmp",data);
                try(InputStream in=context.getAssets().open("ocr/"+language+".traineddata");OutputStream out=new FileOutputStream(temp)){
                    byte[] buffer=new byte[32768];int n;while((n=in.read(buffer))!=-1){check();out.write(buffer,0,n);}
                }catch(Throwable e){temp.delete();throw e;}
                if(!temp.renameTo(model)){temp.delete();throw new IOException("Could not prepare text recognition.");}
            }
            check();tess=new TessBaseAPI();
            if(!tess.init(dataRoot.getAbsolutePath(),"slk+eng",TessBaseAPI.OEM_LSTM_ONLY))throw new IOException("Text recognition could not start.");
            String text=recognizePass(tess,bitmap,TessBaseAPI.PageSegMode.PSM_AUTO);
            if(text==null||text.isBlank())text=recognizePass(tess,bitmap,TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT);
            check();String result=text==null?"":text.strip();return new Result(result.substring(0,Math.min(100000,result.length())),preview);
        }finally{
            synchronized(this){active=null;if(tess!=null)tess.recycle();}
            if(bitmap!=null)bitmap.recycle();
        }
    }
    private String preview(Bitmap source)throws IOException {
        double scale=Math.min(1,1600d/Math.max(source.getWidth(),source.getHeight()));
        Bitmap image=Bitmap.createBitmap(Math.max(1,(int)(source.getWidth()*scale)),Math.max(1,(int)(source.getHeight()*scale)),Bitmap.Config.ARGB_8888);
        try{
            Canvas canvas=new Canvas(image);canvas.drawColor(Color.WHITE);canvas.drawBitmap(source,null,new Rect(0,0,image.getWidth(),image.getHeight()),new Paint(Paint.FILTER_BITMAP_FLAG));
            for(int quality=88;quality>=40;quality-=12){check();ByteArrayOutputStream out=new ByteArrayOutputStream();if(!image.compress(Bitmap.CompressFormat.JPEG,quality,out))throw new IOException("Could not prepare the photo preview.");if(out.size()<=700*1024)return "data:image/jpeg;base64,"+android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);}
            Bitmap smaller=Bitmap.createScaledBitmap(image,Math.max(1,image.getWidth()/2),Math.max(1,image.getHeight()/2),true);try{ByteArrayOutputStream out=new ByteArrayOutputStream();smaller.compress(Bitmap.CompressFormat.JPEG,70,out);return "data:image/jpeg;base64,"+android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);}finally{smaller.recycle();}
        }finally{image.recycle();}
    }
    private String recognizePass(TessBaseAPI tess,Bitmap bitmap,int mode){
        check();tess.setPageSegMode(mode);tess.setImage(bitmap);
        synchronized(this){check();active=tess;}
        try{tess.getHOCRText(0);}finally{synchronized(this){active=null;}}
        check();return tess.getUTF8Text();
    }
    static Bitmap decode(byte[] bytes)throws IOException {
        BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(bytes,0,bytes.length,bounds);
        if(bounds.outWidth<=0||bounds.outHeight<=0)throw new IOException("This file is not a supported image.");
        if(Build.VERSION.SDK_INT>=28){return ImageDecoder.decodeBitmap(ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes)),(decoder,info,source)->{
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            int w=info.getSize().getWidth(),h=info.getSize().getHeight();double scale=Math.min(1,Math.min(3072d/Math.max(w,h),Math.sqrt(6000000d/((double)w*h))));
            decoder.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
        });}
        int sample=1;while(Math.max(bounds.outWidth,bounds.outHeight)/sample>3072||(double)bounds.outWidth*bounds.outHeight/sample/sample>6000000)sample*=2;
        bounds.inJustDecodeBounds=false;bounds.inSampleSize=sample;bounds.inPreferredConfig=Bitmap.Config.ARGB_8888;
        Bitmap bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.length,bounds);
        if(bitmap==null)throw new IOException("Could not decode this photo.");
        int orientation=ExifInterface.ORIENTATION_NORMAL;
        try{orientation=new ExifInterface(new ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL);}catch(IOException ignored){}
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
