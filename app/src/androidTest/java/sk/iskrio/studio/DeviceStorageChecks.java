package sk.iskrio.studio;
import android.content.Context;import android.app.usage.*;import android.os.storage.StorageManager;import org.json.JSONObject;
final class DeviceStorageChecks {
 static JSONObject run(Context context)throws Exception {
  StorageStats stats=context.getSystemService(StorageStatsManager.class).queryStatsForUid(StorageManager.UUID_DEFAULT,context.getApplicationInfo().uid);
  return new JSONObject().put("appBytes",stats.getAppBytes()).put("dataBytes",stats.getDataBytes()).put("cacheBytes",stats.getCacheBytes());
 }
}
