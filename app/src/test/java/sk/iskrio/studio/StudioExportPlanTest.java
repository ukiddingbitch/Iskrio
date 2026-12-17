package sk.iskrio.studio;
import org.json.*;import org.junit.Test;import static org.junit.Assert.*;

public class StudioExportPlanTest {
 @Test public void staticGraphicsCanBeCachedButAnimatedPixelsCannot()throws Exception {
  assertTrue(StudioExportPlan.cacheGraphic(new JSONObject().put("rotation",18).put("opacity",.7)));
  for(String key:new String[]{"animIn","animOut","loop"})assertFalse(StudioExportPlan.cacheGraphic(new JSONObject().put(key,"fade")));
  assertFalse(StudioExportPlan.cacheGraphic(new JSONObject().put("keyframes",new JSONArray().put(new JSONObject().put("timeMs",0)))));
 }
 private JSONObject baseProject()throws Exception{return new JSONObject().put("video",new JSONObject().put("mode","tracks").put("tracks",new JSONArray().put(new JSONObject().put("id","top")).put(new JSONObject().put("id","base")).put(new JSONObject().put("id","below"))));}
 private JSONArray baseClip()throws Exception{return new JSONArray().put(new JSONObject().put("trackId","base"));}
 private JSONObject graphic(String track)throws Exception{JSONObject l=new JSONObject();if(track!=null)l.put("trackId",track);return new JSONObject().put("layer",l);}
 @Test public void reusesPreparedVideoWithGraphicsAboveIt()throws Exception {
  assertTrue(StudioExportPlan.preparedBase(baseProject(),baseClip(),4,4,new JSONArray().put(graphic("top")).put(graphic("base")).put(graphic(null))));
  assertFalse(StudioExportPlan.preparedBase(baseProject(),baseClip(),4,5,new JSONArray()));
 }
 @Test public void neverLiftsUnderlaysAboveVideoOrReusesTransformedBase()throws Exception {
  assertFalse(StudioExportPlan.preparedBase(baseProject(),baseClip(),4,4,new JSONArray().put(graphic("below"))));
  assertFalse(StudioExportPlan.preparedBase(baseProject(),baseClip(),4,4,new JSONArray().put(graphic("missing"))));
  JSONArray clip=baseClip();clip.getJSONObject(0).put("opacity",.5);assertFalse(StudioExportPlan.preparedBase(baseProject(),clip,4,4,new JSONArray()));
 }
 @Test public void keepsTrackOrderAndGlobalGraphicsOnTop()throws Exception {
  JSONObject top=graphic("top"),base=graphic("base"),global=graphic(null);JSONArray ordered=StudioExportPlan.orderedGraphics(baseProject(),new JSONArray().put(global).put(top).put(base));
  assertSame(base,ordered.getJSONObject(0));assertSame(top,ordered.getJSONObject(1));assertSame(global,ordered.getJSONObject(2));
 }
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
