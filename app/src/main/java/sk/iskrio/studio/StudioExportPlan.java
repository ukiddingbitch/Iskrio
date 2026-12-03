package sk.iskrio.studio;

import org.json.*;

/** Safe one-pass plan: preserve every edit, skip only empty composition stages. */
final class StudioExportPlan {
    private static boolean empty(JSONObject object,String key){JSONArray a=object.optJSONArray(key);return a==null||a.length()==0;}
    static boolean singlePass(JSONObject request,JSONObject project,JSONArray ordered,double total)throws JSONException {
        if(ordered.length()!=1||request.optBoolean("audioOnly")||!request.optString("format","mp4").equals("mp4"))return false;
        if(!empty(project,"layers")||!empty(project,"pips")||!empty(project,"audioTracks")||!empty(project,"captions")||!empty(request,"layerImages"))return false;
        if(request.optDouble("rangeStartMs",0)!=0||Math.abs(request.optDouble("rangeEndMs",total*1000)-total*1000)>.001)return false;
        JSONObject video=project.getJSONObject("video"),clip=ordered.getJSONObject(0);
        if(!video.optString("mode").equals("tracks"))return true;
        if(clip.optBoolean("hidden")||clip.optDouble("atMs",0)!=0||clip.optDouble("layerScale",1)!=1||clip.optDouble("layerX",.5)!=.5||clip.optDouble("layerY",.5)!=.5||clip.optDouble("opacity",1)!=1)return false;
        JSONArray tracks=video.optJSONArray("tracks");if(tracks!=null)for(int n=0;n<tracks.length();n++){JSONObject track=tracks.getJSONObject(n);if(track.optString("id").equals(clip.optString("trackId"))&&track.optBoolean("hidden"))return false;}
        return true;
    }
    private StudioExportPlan(){}
}
