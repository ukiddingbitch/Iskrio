package sk.iskrio.studio;
import android.content.*;import android.content.pm.*;import android.net.Uri;import android.provider.MediaStore;
import java.util.*;import org.json.JSONObject;

/** Camera discovery faults are injected; actual capture/permission UI is checked separately. */
final class CameraCaptureChecks {
    private static ResolveInfo activity(String pkg,String name) {
        ResolveInfo info=new ResolveInfo();info.activityInfo=new ActivityInfo();
        info.activityInfo.packageName=pkg;info.activityInfo.name=name;info.activityInfo.enabled=true;info.activityInfo.exported=true;return info;
    }
    static JSONObject run()throws Exception {
        Uri uri=Uri.parse("content://sk.iskrio.studio.ocr.files/capture/test.jpg");
        ResolveInfo camera=activity("test.user.camera","test.user.camera.Main"),capture=activity("test.user.camera","test.user.camera.Capture");
        CameraCapture.Resolver hiddenCapture=new CameraCapture.Resolver(){
            public ResolveInfo preferred(Intent i){return MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA.equals(i.getAction())?camera:null;}
            public List<ResolveInfo> handlers(Intent i){return MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA.equals(i.getAction())?Collections.singletonList(camera):Collections.emptyList();}
        };
        List<Intent> targets=CameraCapture.targets(hiddenCapture,uri);
        if(targets.size()!=1||targets.get(0).getComponent()!=null)throw new AssertionError("Unadvertised launcher was used for capture");
        for(Intent i:targets)if(!MediaStore.ACTION_IMAGE_CAPTURE.equals(i.getAction())||!uri.equals(i.getParcelableExtra(MediaStore.EXTRA_OUTPUT))||i.getClipData()==null||(i.getFlags()&CameraCapture.GRANTS)!=CameraCapture.GRANTS)throw new AssertionError("Full photo output/grants lost");
        CameraCapture.Resolver typed=new CameraCapture.Resolver(){
            public ResolveInfo preferred(Intent i){return MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA.equals(i.getAction())?camera:"image/jpeg".equals(i.getType())?capture:null;}
            public List<ResolveInfo> handlers(Intent i){return MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA.equals(i.getAction())?Collections.singletonList(camera):"image/jpeg".equals(i.getType())?Collections.singletonList(capture):Collections.emptyList();}
        };
        List<Intent> typedTargets=CameraCapture.targets(typed,uri);if(!"image/jpeg".equals(typedTargets.get(0).getType())||typedTargets.get(0).getComponent()==null)throw new AssertionError("Typed capture handler was not preferred");
        CameraCapture.Resolver rejectedImplicit=new CameraCapture.Resolver(){
            public ResolveInfo preferred(Intent i){return null;}
            public List<ResolveInfo> handlers(Intent i){return MediaStore.ACTION_IMAGE_CAPTURE.equals(i.getAction())?Collections.singletonList(capture):Collections.emptyList();}
        };
        final int[] attempts={0};CameraCapture.attempt(CameraCapture.targets(rejectedImplicit,uri),i->{attempts[0]++;if(i.getComponent()==null)throw new ActivityNotFoundException();});
        if(attempts[0]!=1)throw new AssertionError("Explicit handler was not attempted before implicit dispatch");
        CameraCapture.Resolver chooser=new CameraCapture.Resolver(){
            public ResolveInfo preferred(Intent i){return activity("com.android.intentresolver","com.android.intentresolver.ChooserActivity");}
            public List<ResolveInfo> handlers(Intent i){return Collections.emptyList();}
        };
        List<Intent> noCamera=CameraCapture.targets(chooser,uri);if(noCamera.size()!=1||noCamera.get(0).getComponent()!=null)throw new AssertionError("Chooser treated as camera");
        try{CameraCapture.attempt(noCamera,i->{throw new ActivityNotFoundException();});throw new AssertionError("No camera did not fail");}catch(ActivityNotFoundException expected){}
        try{CameraCapture.attempt(noCamera,i->{throw new SecurityException();});throw new AssertionError("Security denial hidden as missing camera");}catch(SecurityException expected){}
        return new JSONObject().put("unadvertisedLauncherExcluded",true).put("explicitCaptureBeforeImplicitDispatch",true).put("fullResolutionOutputAndGrants",true).put("typedCapturePreferred",true).put("chooserNotCamera",true).put("missingCamera",true).put("securityDenial",true);
    }
}
