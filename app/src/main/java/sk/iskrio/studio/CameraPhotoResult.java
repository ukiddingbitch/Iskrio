package sk.iskrio.studio;

import android.content.*;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.MediaStore;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import java.io.*;

/** Recover a real photo URI without substituting the small thumbnail extra. */
final class CameraPhotoResult {
    static final long MAX_BYTES=40L*1024*1024;
    static boolean valid(File photo) {
        if(photo==null||!photo.isFile()||photo.length()==0||photo.length()>MAX_BYTES)return false;
        BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(photo.getAbsolutePath(),bounds);
        return bounds.outWidth>0&&bounds.outHeight>0;
    }
    static Uri returnedUri(Intent result){
        if(result==null)return null;Uri uri=result.getData();
        if(uri==null&&result.getClipData()!=null&&result.getClipData().getItemCount()>0)uri=result.getClipData().getItemAt(0).getUri();
        if(uri==null){Object extra=result.getParcelableExtra(MediaStore.EXTRA_OUTPUT);if(extra instanceof Uri)uri=(Uri)extra;}
        return uri!=null&&"content".equals(uri.getScheme())&&uri.toString().length()<=4096?uri:null;
    }
    static boolean recover(Context context,File photo,Uri uri,BooleanSupplier cancelled)throws IOException {
        if(cancelled.getAsBoolean())throw new CancellationException();
        if(valid(photo))return true;
        if(photo==null||uri==null||!"content".equals(uri.getScheme()))return false;
        File temporary=File.createTempFile("recovered-",".image",photo.getParentFile());
        try {
            try(InputStream in=context.getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(temporary)) {
                if(in==null)return false;byte[] buffer=new byte[32768];long bytes=0;int n;
                while((n=in.read(buffer))!=-1){if(cancelled.getAsBoolean())throw new CancellationException();bytes+=n;if(bytes>MAX_BYTES)throw new IOException("Choose a photo smaller than 40 MB.");out.write(buffer,0,n);}
            }
            if(!valid(temporary))return false;
            if(cancelled.getAsBoolean())throw new CancellationException();
            if(!temporary.renameTo(photo))throw new IOException("Could not keep the camera photo. Try importing the image.");
            return true;
        } finally {temporary.delete();}
    }
    private CameraPhotoResult(){}
}
