package sk.iskrio.studio;

import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.MediaStore;
import java.util.*;

/** Discover camera components dynamically; never rely on a manufacturer's package name. */
final class CameraCapture {
    static final int GRANTS=Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
    interface Resolver {
        ResolveInfo preferred(Intent intent);
        List<ResolveInfo> handlers(Intent intent);
    }
    interface Starter { void start(Intent intent); }

    static Intent output(Uri uri) {
        Intent intent=new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT,uri).addFlags(GRANTS);
        intent.setClipData(ClipData.newRawUri("Photo",uri));
        return intent;
    }
    private static boolean usable(ResolveInfo info) {
        if(info==null||info.activityInfo==null)return false;
        ActivityInfo a=info.activityInfo;
        return a.exported&&a.enabled&&a.packageName!=null&&a.name!=null
            &&!a.packageName.equals("android"); // Exclude the resolver/chooser, not third-party cameras.
    }
    private static ComponentName component(ResolveInfo info) {
        return new ComponentName(info.activityInfo.packageName,info.activityInfo.name);
    }
    private static boolean listed(ResolveInfo preferred,List<ResolveInfo> handlers) {
        if(!usable(preferred))return false;
        for(ResolveInfo handler:handlers)if(usable(handler)&&component(preferred).equals(component(handler)))return true;
        return false;
    }
    private static void add(List<Intent> targets,Intent base,ResolveInfo info) {
        if(!usable(info))return;
        ComponentName name=component(info);
        for(Intent target:targets)if(name.equals(target.getComponent())&&Objects.equals(base.getType(),target.getType()))return;
        targets.add(new Intent(base).setComponent(name));
    }
    private static List<Intent> forms(Uri uri){
        List<Intent> result=new ArrayList<>();result.add(output(uri));result.add(output(uri).setType("image/jpeg"));result.add(output(uri).setType("image/*"));return result;
    }
    private static void cameraPackage(List<Intent> targets,Resolver resolver,Intent base,ResolveInfo camera) {
        if(!usable(camera))return;
        Intent scoped=new Intent(base).setPackage(camera.activityInfo.packageName);
        List<ResolveInfo> captures=resolver.handlers(scoped);ResolveInfo preferred=resolver.preferred(scoped);
        if(listed(preferred,captures))add(targets,base,preferred);
        for(ResolveInfo capture:captures)add(targets,base,capture);
    }
    static List<Intent> targets(Resolver resolver,Uri uri) {
        Intent still=new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);List<Intent> result=new ArrayList<>();
        List<ResolveInfo> cameras=resolver.handlers(still);ResolveInfo preferred=resolver.preferred(still);
        List<Intent> forms=forms(uri);
        if(listed(preferred,cameras))for(Intent base:forms)cameraPackage(result,resolver,base,preferred);
        // A failed implicit launch may also queue RESULT_CANCELED. Exhaust explicit,
        // advertised capture components before making an implicit dispatch attempt.
        for(Intent base:forms){
            List<ResolveInfo> captures=resolver.handlers(base);ResolveInfo first=resolver.preferred(base);
            if(listed(first,captures))add(result,base,first);
            for(ResolveInfo capture:captures)add(result,base,capture);
            for(ResolveInfo camera:cameras)cameraPackage(result,resolver,base,camera);
        }
        if(result.isEmpty())result.add(output(uri));
        return result;
    }
    static void attempt(List<Intent> targets,Starter starter) {
        SecurityException denied=null;
        for(Intent target:targets)try { starter.start(target);return; }
        catch(ActivityNotFoundException ignored) { /* Try an explicit camera component next. */ }
        catch(SecurityException e) { denied=e; }
        if(denied!=null)throw denied;
        throw new ActivityNotFoundException("No camera capture activity could be started.");
    }
    static void launch(Context context,Uri uri,Starter starter) {
        PackageManager pm=context.getPackageManager();
        Resolver resolver=new Resolver() {
            public ResolveInfo preferred(Intent intent){return pm.resolveActivity(intent,PackageManager.MATCH_DEFAULT_ONLY);}
            public List<ResolveInfo> handlers(Intent intent){return pm.queryIntentActivities(intent,PackageManager.MATCH_ALL);}
        };
        attempt(targets(resolver,uri),intent->{
            String pkg=intent.getComponent()==null?null:intent.getComponent().getPackageName();
            try {
                if(pkg!=null)context.grantUriPermission(pkg,uri,GRANTS);
                starter.start(intent);
            } catch(ActivityNotFoundException|SecurityException e) {
                if(pkg!=null)context.revokeUriPermission(pkg,uri,GRANTS);
                throw e;
            }
        });
    }
    private CameraCapture(){}
}
