package sk.iskrio.studio;
import org.junit.Test;import static org.junit.Assert.*;
public class MediaLimitsTest {
 @Test public void acceptsThirtyMinutesAndTwoGibibytes(){MediaLimits.video(2L*1024*1024*1024,1800000);}
 @Test public void rejectsAboveEitherBound(){assertThrows(IllegalArgumentException.class,()->MediaLimits.video(2L*1024*1024*1024+1,1800000));assertThrows(IllegalArgumentException.class,()->MediaLimits.video(1,1800001));}
 @Test public void imagesKeepSeparateMemorySafeLimit(){assertEquals(40L*1024*1024,MediaLimits.IMAGE_BYTES);assertTrue(MediaLimits.VIDEO_BYTES>MediaLimits.IMAGE_BYTES);}
 @Test public void videoPackageNamesCannotEscapePrivateStorage(){assertTrue(VideoArchive.validMediaEntry("videos/12345678-1234-1234-1234-123456789012/source.mp4"));for(String path:new String[]{"../source.mp4","videos/../../secret","/videos/a/source.mp4","videos/12345678-1234-1234-1234-123456789012/other.mp4"})assertFalse(VideoArchive.validMediaEntry(path));}
 @Test public void exportAcceptsWholeSectionsBeyondTenMinutes(){for(double seconds:new double[]{600,600.001,601,900,1200,1800})assertEquals(seconds,MediaLimits.editDurationSeconds(seconds),0.000001);}
 @Test public void exportRejectsInvalidAndOverThirtyMinuteEditedLengths(){for(double seconds:new double[]{0,-1,Double.NaN,Double.POSITIVE_INFINITY,1800.001,2400})assertThrows(IllegalArgumentException.class,()->MediaLimits.editDurationSeconds(seconds));assertTrue(assertThrows(IllegalArgumentException.class,()->MediaLimits.editDurationSeconds(2400)).getMessage().contains("30 minutes"));}
}
