package sk.iskrio.studio;
final class MediaLimits {
 static final long VIDEO_BYTES=2L*1024*1024*1024, VIDEO_DURATION_MS=1800000, IMAGE_BYTES=40L*1024*1024;
 static final int MAX_VIDEO_SAMPLES=250000;
 static double editDurationSeconds(double seconds){
  if(!Double.isFinite(seconds)||seconds<=0)throw new IllegalArgumentException("Select a non-empty video section before exporting.");
  if(seconds>VIDEO_DURATION_MS/1000d+0.000001)throw new IllegalArgumentException("The edited video exceeds 30 minutes. Trim it or increase playback speed.");
  return Math.min(seconds,VIDEO_DURATION_MS/1000d);
 }
 static void video(long bytes,long duration){if(bytes<1||bytes>VIDEO_BYTES)throw new IllegalArgumentException("Videos must be no larger than 2 GiB.");if(duration<1||duration>VIDEO_DURATION_MS)throw new IllegalArgumentException("Videos must be no longer than 30 minutes.");}
}
