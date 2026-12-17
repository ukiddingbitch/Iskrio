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
    static boolean cacheGraphic(JSONObject layer){
        JSONArray keys=layer.optJSONArray("keyframes");if(keys!=null&&keys.length()>0)return false;
        for(String key:new String[]{"animIn","animOut","loop"}){String value=layer.optString(key,"none");if(!value.isEmpty()&&!value.equals("none"))return false;}
        return true;
    }
    static boolean preparedBase(JSONObject project,JSONArray clips,double clipDuration,double total,JSONArray images)throws JSONException {
        if(clips.length()!=1||Math.abs(clipDuration-total)>.000001)return false;
        JSONObject video=project.getJSONObject("video"),clip=clips.getJSONObject(0);if(!video.optString("mode").equals("tracks"))return false;
        if(clip.optBoolean("hidden")||clip.optDouble("atMs",0)!=0||clip.optDouble("layerScale",1)!=1||clip.optDouble("layerX",.5)!=.5||clip.optDouble("layerY",.5)!=.5||clip.optDouble("opacity",1)!=1)return false;
        JSONArray tracks=video.getJSONArray("tracks");int base=-1;
        for(int t=0;t<tracks.length();t++)if(tracks.getJSONObject(t).optString("id").equals(clip.optString("trackId"))){if(tracks.getJSONObject(t).optBoolean("hidden"))return false;base=t;}
        if(base<0)return false;
        if(images!=null)for(int n=0;n<images.length();n++){JSONObject layer=images.getJSONObject(n).getJSONObject("layer");if(!layer.has("trackId"))continue;int index=-1;for(int t=0;t<tracks.length();t++)if(tracks.getJSONObject(t).optString("id").equals(layer.optString("trackId")))index=t;if(index<0||index>base&&!tracks.getJSONObject(index).optBoolean("hidden"))return false;}
        return true;
    }
    static JSONArray orderedGraphics(JSONObject project,JSONArray images)throws JSONException {
        JSONArray result=new JSONArray();if(images==null)return result;JSONArray tracks=project.getJSONObject("video").getJSONArray("tracks");
        for(int t=tracks.length()-1;t>=0;t--){JSONObject track=tracks.getJSONObject(t);if(track.optBoolean("hidden"))continue;for(int n=0;n<images.length();n++)if(images.getJSONObject(n).getJSONObject("layer").optString("trackId").equals(track.optString("id")))result.put(images.getJSONObject(n));}
        for(int n=0;n<images.length();n++)if(!images.getJSONObject(n).getJSONObject("layer").has("trackId"))result.put(images.getJSONObject(n));return result;
    }
    private StudioExportPlan(){}
}
