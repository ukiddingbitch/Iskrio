package sk.iskrio.studio;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Size;
import android.view.*;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.camera.core.*;
import androidx.camera.core.resolutionselector.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import java.io.*;

/** Private, offline camera capture; does not depend on an external camera app. */
public final class TextCameraActivity extends ComponentActivity {
    private PreviewView preview;
    private ImageCapture imageCapture;
    private androidx.camera.core.Camera camera;
    private Button shutter,light;
    private File photo;
    private boolean capturing,torch;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);setResult(RESULT_CANCELED);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        String name=getIntent().getStringExtra("photoName");
        if(name==null||!name.matches("capture-[A-Za-z0-9-]+\\.jpg")){fail("Could not prepare the camera.");return;}
        photo=new File(getCacheDir(),"ocr-camera/"+name);
        FrameLayout root=new FrameLayout(this);root.setBackgroundColor(Color.rgb(20,27,35));
        root.setOnApplyWindowInsetsListener((view,insets)->{if(android.os.Build.VERSION.SDK_INT>=30){android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());view.setPadding(bars.left,bars.top,bars.right,bars.bottom);}else view.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets;});
        preview=new PreviewView(this);preview.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);preview.setScaleType(PreviewView.ScaleType.FIT_CENTER);
        FrameLayout.LayoutParams picture=new FrameLayout.LayoutParams(-1,-1);picture.topMargin=dp(70);picture.bottomMargin=dp(114);root.addView(preview,picture);
        Button close=button("×","Cancel photo");FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(dp(54),dp(54),Gravity.TOP|Gravity.START);cp.setMargins(dp(12),dp(8),0,0);root.addView(close,cp);close.setOnClickListener(v->finish());
        TextView title=new TextView(this);title.setText("Take photo");title.setTextColor(Color.WHITE);title.setTextSize(19);title.setGravity(Gravity.CENTER);FrameLayout.LayoutParams tp=new FrameLayout.LayoutParams(dp(190),dp(60),Gravity.TOP|Gravity.CENTER_HORIZONTAL);root.addView(title,tp);
        light=button("Light","Toggle camera light");FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(dp(76),dp(54),Gravity.TOP|Gravity.END);lp.setMargins(0,dp(8),dp(12),0);root.addView(light,lp);light.setVisibility(View.GONE);light.setOnClickListener(v->{if(camera!=null){torch=!torch;camera.getCameraControl().enableTorch(torch);light.setText(torch?"Light on":"Light");}});
        shutter=button("●","Take photo");shutter.setTextSize(42);shutter.setTextColor(Color.rgb(216,249,145));shutter.setEnabled(false);FrameLayout.LayoutParams sp=new FrameLayout.LayoutParams(dp(82),dp(82),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);sp.bottomMargin=dp(18);root.addView(shutter,sp);shutter.setOnClickListener(v->capture());
        preview.setOnTouchListener((v,e)->{if(e.getAction()==MotionEvent.ACTION_UP&&camera!=null){MeteringPoint point=preview.getMeteringPointFactory().createPoint(e.getX(),e.getY());camera.getCameraControl().startFocusAndMetering(new FocusMeteringAction.Builder(point).build());v.performClick();}return true;});
        setContentView(root);
        if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)startCamera();else requestPermissions(new String[]{Manifest.permission.CAMERA},71);
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private Button button(String text,String label){Button b=new Button(this);b.setText(text);b.setContentDescription(label);b.setTextColor(Color.WHITE);b.setAllCaps(false);b.setTextSize(14);b.setPadding(dp(6),0,dp(6),0);GradientDrawable bg=new GradientDrawable();bg.setColor(Color.rgb(32,42,53));bg.setCornerRadius(dp(28));b.setBackground(bg);return b;}
    private void startCamera(){
        com.google.common.util.concurrent.ListenableFuture<ProcessCameraProvider> future=ProcessCameraProvider.getInstance(this);
        future.addListener(()->{if(isFinishing()||isDestroyed())return;try{
            ProcessCameraProvider provider=future.get();
            CameraSelector selector=provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)?CameraSelector.DEFAULT_BACK_CAMERA:CameraSelector.DEFAULT_FRONT_CAMERA;
            if(!provider.hasCamera(selector)){fail("No camera is available. You can still import an image.");return;}
            Preview stream=new Preview.Builder().build();stream.setSurfaceProvider(preview.getSurfaceProvider());
            ResolutionSelector resolution=new ResolutionSelector.Builder().setResolutionStrategy(new ResolutionStrategy(new Size(1920,2560),ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER)).build();
            imageCapture=new ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).setJpegQuality(94).setResolutionSelector(resolution).build();
            camera=provider.bindToLifecycle(this,selector,stream,imageCapture);shutter.setEnabled(true);light.setVisibility(camera.getCameraInfo().hasFlashUnit()?View.VISIBLE:View.GONE);
            camera.getCameraInfo().getCameraState().observe(this,state->{if(state.getError()!=null){int code=state.getError().getCode();if(code==CameraState.ERROR_CAMERA_DISABLED||code==CameraState.ERROR_CAMERA_FATAL_ERROR)fail("The camera is blocked or unavailable. You can still import an image.");}});
        }catch(Exception e){fail("Could not open the camera. You can still import an image.");}},ContextCompat.getMainExecutor(this));
    }
    private void capture(){if(capturing||imageCapture==null)return;capturing=true;shutter.setEnabled(false);imageCapture.setTargetRotation(preview.getDisplay()==null?Surface.ROTATION_0:preview.getDisplay().getRotation());
        imageCapture.takePicture(new ImageCapture.OutputFileOptions.Builder(photo).build(),ContextCompat.getMainExecutor(this),new ImageCapture.OnImageSavedCallback(){
            @Override public void onImageSaved(ImageCapture.OutputFileResults result){if(isFinishing()||isDestroyed()){photo.delete();return;}if(photo.length()==0){onError(new ImageCaptureException(ImageCapture.ERROR_FILE_IO,"Empty photo",null));return;}setResult(RESULT_OK);finish();}
            @Override public void onError(ImageCaptureException exception){if(isFinishing()||isDestroyed())return;capturing=false;shutter.setEnabled(true);Toast.makeText(TextCameraActivity.this,"Could not take this photo. Try again.",Toast.LENGTH_LONG).show();}
        });
    }
    private void fail(String message){setResult(RESULT_CANCELED,new Intent().putExtra("cameraError",message));finish();}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==71){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startCamera();else fail("Camera access was not granted. You can still import an image.");}}
}
