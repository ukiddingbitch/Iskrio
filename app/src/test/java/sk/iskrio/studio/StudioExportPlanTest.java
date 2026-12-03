package sk.iskrio.studio;
import org.json.*;import org.junit.Test;import static org.junit.Assert.*;

public class StudioExportPlanTest {
 private JSONObject project()throws JSONException{return new JSONObject().put("video",new JSONObject().put("mode","tracks").put("tracks",new JSONArray().put(new JSONObject().put("id","track-1"))));}
 private JSONArray clips()throws JSONException{return new JSONArray().put(new JSONObject().put("trackId","track-1").put("startMs",1000).put("endMs",601000).put("speed",2).put("cropX",.1).put("cropW",.8));}
 @Test public void keepsTrimCropAndSpeedInSingleRender()throws Exception {assertTrue(StudioExportPlan.singlePass(new JSONObject(),project(),clips(),300));}
 @Test public void compositionAndRangeChangesStayOnFullRenderer()throws Exception {
  for(String key:new String[]{"layers","pips","audioTracks","captions"})assertFalse(StudioExportPlan.singlePass(new JSONObject(),project().put(key,new JSONArray().put(new JSONObject())),clips(),300));
  assertFalse(StudioExportPlan.singlePass(new JSONObject().put("layerImages",new JSONArray().put(new JSONObject())),project(),clips(),300));
  assertFalse(StudioExportPlan.singlePass(new JSONObject().put("rangeStartMs",100),project(),clips(),300));
  assertFalse(StudioExportPlan.singlePass(new JSONObject().put("audioOnly",true),project(),clips(),300));
 }
 @Test public void transformedOrHiddenTrackIsNeverDropped()throws Exception {
  for(String key:new String[]{"atMs","layerScale","layerX","layerY","opacity"}){JSONArray clips=clips();clips.getJSONObject(0).put(key,.2);assertFalse(StudioExportPlan.singlePass(new JSONObject(),project(),clips,300));}
  JSONArray clips=clips();clips.getJSONObject(0).put("hidden",true);assertFalse(StudioExportPlan.singlePass(new JSONObject(),project(),clips,300));
  JSONObject project=project();project.getJSONObject("video").getJSONArray("tracks").getJSONObject(0).put("hidden",true);assertFalse(StudioExportPlan.singlePass(new JSONObject(),project,clips(),300));
 }
}
