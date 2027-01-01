package so2.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class PriceForecastTest {
    @Test public void refusesShortOrTooRecentHistory(){
        assertFalse(PriceForecast.calculate(new long[]{1,2,3,4},new double[]{10,11,12,13}).available);
        assertFalse(PriceForecast.calculate(new long[]{1,2,3,4,5},new double[]{10,11,12,13,14}).available);
    }
    @Test public void producesDampedExponentialOutlookForSufficientHistory(){
        long day=86400000L;
        long[] t={1,1+day,1+2*day,1+3*day,1+4*day,1+5*day};
        double[] p={100,103,106,109,112,115};
        PriceForecast.Result r=PriceForecast.calculate(t,p);
        assertTrue(r.available);
        assertTrue(r.day1>115);
        assertTrue(r.day3>r.day1);
        assertTrue(r.day7>r.day3);
        assertTrue(r.low1<r.day1 && r.high1>r.day1);
        assertTrue(r.day7<130); // damping prevents an aggressive runaway trend.
    }
    @Test public void flatHistoryPredictsNearCurrentPrice(){
        long day=86400000L;
        PriceForecast.Result r=PriceForecast.calculate(new long[]{1,1+day,1+2*day,1+3*day,1+4*day},new double[]{100,100,100,100,100});
        assertTrue(r.available);
        assertEquals(100,r.day7,0.01);
    }
}
