package so2.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class MarketIntelligenceTest {
    @Test public void calculatesMedianAndRange() {
        MarketIntelligence.Result r=MarketIntelligence.analyze(10,11,12,13,14);
        assertEquals(12,r.median,0.000001);
        assertEquals(10,r.minimum,0.000001);
        assertEquals(14,r.maximum,0.000001);
        assertEquals(5, r.count);
        assertTrue(r.enoughData);
    }
    @Test public void flagsExtremePricesWithoutDiscardingThem() {
        MarketIntelligence.Result r=MarketIntelligence.analyze(10,11,12,13,80);
        assertEquals(1,r.suspiciousCount);
        assertEquals(80,r.maximum,0.000001);
        assertEquals("ЕСТЬ ВЫБРОСЫ",MarketIntelligence.qualityLabel(r));
    }
    @Test public void marksSmallSamplesAsUnreliable() {
        MarketIntelligence.Result r=MarketIntelligence.analyze(10,11,12);
        assertFalse(r.enoughData);
        assertEquals("МАЛАЯ ВЫБОРКА",MarketIntelligence.qualityLabel(r));
        assertTrue(MarketIntelligence.explanation(r).contains("минимум четыре"));
    }
    @Test public void filtersInvalidValuesAndHandlesEmptyInput() {
        MarketIntelligence.Result r=MarketIntelligence.analyze(10,Double.NaN,-1,0,11);
        assertEquals(2,r.count);
        assertEquals(10.5,r.median,0.000001);
        assertEquals(0,MarketIntelligence.analyze(Double.NaN,0,-1).count);
        assertEquals("НЕТ ДАННЫХ",MarketIntelligence.qualityLabel(null));
    }
    @Test public void detectsWideSpreadEvenWithoutSingleOutlier() {
        MarketIntelligence.Result r=MarketIntelligence.analyze(10,12,14,16,18);
        assertTrue(r.spreadPercent>25);
        assertEquals("ВЫСОКИЙ РАЗБРОС",MarketIntelligence.qualityLabel(r));
    }
}
