package so2.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class PriceHistoryHealthTest {
    private static final long DAY=86400000L;
    @Test public void flagsStaleHistory(){
        PriceHistoryHealth.Result r=PriceHistoryHealth.analyze(
            new long[]{DAY,2*DAY},new double[]{10,11},10*DAY,3);
        assertTrue(r.stale);
        assertEquals("ИСТОРИЯ УСТАРЕЛА",PriceHistoryHealth.label(r));
    }
    @Test public void detectsSuddenPriceSpike(){
        PriceHistoryHealth.Result r=PriceHistoryHealth.analyze(
            new long[]{7*DAY,8*DAY,9*DAY},new double[]{10,10.2,16},10*DAY,7);
        assertTrue(r.volatileMarket);
        assertTrue(r.maxMovePercent>50);
    }
    @Test public void reportsFreshStableHistory(){
        PriceHistoryHealth.Result r=PriceHistoryHealth.analyze(
            new long[]{6*DAY,7*DAY,8*DAY,9*DAY,10*DAY},
            new double[]{10,10.1,10.05,10.12,10.08},10*DAY,7);
        assertFalse(r.stale);
        assertFalse(r.volatileMarket);
        assertEquals("ИСТОРИЯ АКТУАЛЬНА",PriceHistoryHealth.label(r));
    }
    @Test public void ignoresFutureAndInvalidObservations(){
        PriceHistoryHealth.Result r=PriceHistoryHealth.analyze(
            new long[]{DAY,2*DAY,20*DAY},new double[]{10,Double.NaN,999},10*DAY,7);
        assertEquals(1,r.observations);
    }
    @Test public void medianMoveAveragesMiddlePairForEvenSamples(){
        PriceHistoryHealth.Result r=PriceHistoryHealth.analyze(
            new long[]{DAY,2*DAY,3*DAY,4*DAY,5*DAY},
            new double[]{100,110,132,171.6,240.24},5*DAY,7);
        assertEquals(25.0,r.medianMovePercent,0.001);
    }
    @Test public void duplicateTimestampsDoNotInflateHistoryDepth(){
        PriceHistoryHealth.Result r=PriceHistoryHealth.analyze(
            new long[]{DAY,DAY,2*DAY,2*DAY,3*DAY},
            new double[]{10,100,110,111,121},3*DAY,7);
        assertEquals(3,r.observations);
        assertEquals(10.0,r.medianMovePercent,0.001);
        assertEquals("МАЛО НАБЛЮДЕНИЙ",PriceHistoryHealth.label(r));
    }
    @Test public void rejectsUnreasonablyLargeImportedPrices(){
        PriceHistoryHealth.Result r=PriceHistoryHealth.analyze(
            new long[]{DAY,2*DAY,3*DAY},new double[]{10,1000000000d,11},3*DAY,7);
        assertEquals(2,r.observations);
        assertEquals(10.0,r.maxMovePercent,0.001);
    }
    @Test public void emptyHistoryIsNotInvented(){
        PriceHistoryHealth.Result r=PriceHistoryHealth.analyze(new long[0],new double[0],10*DAY,7);
        assertEquals("НЕТ ИСТОРИИ",PriceHistoryHealth.label(r));
    }
}
