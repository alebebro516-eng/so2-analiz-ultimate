package so2.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class RecommendationEngineTest {
    private MarketIntelligence.Result good(){return MarketIntelligence.analyze(10,10.5,11,11.2,11.4);}
    private PriceForecast.Result forecast(boolean rising){
        long day=86400000L;
        double[] prices=rising
            ? new double[]{10,12,14,16,18}
            : new double[]{30,26,23,21,18};
        return PriceForecast.calculate(new long[]{day,2*day,3*day,4*day,5*day},prices);
    }
    private PriceHistoryHealth.Result healthyHistory(){return new PriceHistoryHealth.Result(8,1,2,4,false,false);}
    @Test public void refusesSmallSamplesEvenWithLargeMargin(){
        RecommendationEngine.Result r=RecommendationEngine.evaluate(30,MarketIntelligence.analyze(10,11,12),null,20);
        assertEquals("НЕ СПЕШИ — МАЛО ДАННЫХ",r.verdict);
    }
    @Test public void warnsOnSuspiciousMarketSample(){
        RecommendationEngine.Result r=RecommendationEngine.evaluate(30,MarketIntelligence.analyze(10,11,12,13,80),null,20);
        assertEquals("ПРОВЕРЬ ЦЕНЫ",r.verdict);
    }
    @Test public void mapsNetMarginToConservativeVerdicts(){
        assertEquals("НЕ СТОИТ ПОКА",RecommendationEngine.evaluate(4,good(),null,20).verdict);
        assertEquals("ЛУЧШЕ ПОДОЖДАТЬ",RecommendationEngine.evaluate(10,good(),null,20).verdict);
        assertEquals("ХОРОШИЙ ЗАЗОР",RecommendationEngine.evaluate(18,good(),null,20,healthyHistory()).verdict);
    }
    @Test public void forecastDownsideDowngradesStrongMargin(){
        PriceForecast.Result f=forecast(false);
        assertTrue(f.available);
        RecommendationEngine.Result r=RecommendationEngine.evaluate(20,good(),f,20,healthyHistory());
        assertEquals("ЛУЧШЕ ПОДОЖДАТЬ",r.verdict);
        assertTrue(r.reason.contains("снижения"));
    }
    @Test public void positiveForecastDoesNotInventExtraConfidence(){
        PriceForecast.Result f=forecast(true);
        assertTrue(f.available);
        assertEquals("ХОРОШИЙ ЗАЗОР",RecommendationEngine.evaluate(18,good(),f,20,healthyHistory()).verdict);
    }
    @Test public void missingHistoryCapsStrongVerdict(){
        RecommendationEngine.Result r=RecommendationEngine.evaluate(25,good(),null,20,null);
        assertEquals("ЛУЧШЕ ПОДОЖДАТЬ",r.verdict);
        assertEquals(1,r.level);
    }
    @Test public void staleHistoryBlocksStrongVerdict(){
        PriceHistoryHealth.Result stale=new PriceHistoryHealth.Result(8,12,2,4,true,false);
        assertEquals("ОБНОВИ ИСТОРИЮ",RecommendationEngine.evaluate(25,good(),null,20,stale).verdict);
    }
    @Test public void volatileHistoryBlocksStrongVerdict(){
        PriceHistoryHealth.Result volatileHistory=new PriceHistoryHealth.Result(8,1,18,42,false,true);
        assertEquals("ВЫСОКИЙ РИСК",RecommendationEngine.evaluate(25,good(),null,20,volatileHistory).verdict);
    }

}
