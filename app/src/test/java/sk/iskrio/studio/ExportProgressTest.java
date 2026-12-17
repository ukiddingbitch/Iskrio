package sk.iskrio.studio;
import org.junit.Test;import java.util.*;import static org.junit.Assert.*;
public class ExportProgressTest {
 @Test public void delayedOldCallbacksCannotReverseOrRepeatProgress(){List<Integer> values=new ArrayList<>();ExportProgress p=new ExportProgress(values::add);for(int n:new int[]{0,45,70,72,48,72,95,100,98,101})p.accept(n);assertEquals(Arrays.asList(0,45,70,72,95,100),values);}
 @Test public void encodingTimeMovesWithinStageAndDoesNotPrematurelyFinish(){assertEquals(70,ExportProgress.time(70,95,0,10000));assertEquals(82,ExportProgress.time(70,95,5000,10000));assertEquals(94,ExportProgress.time(70,95,12000,10000));assertEquals(70,ExportProgress.time(70,95,Double.NaN,10000));}
}
