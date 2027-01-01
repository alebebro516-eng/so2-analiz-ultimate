package so2.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class RecommendationEngineTest {
    private MarketIntelligence.Result good(){return MarketIntelligence.analyze(10,10.5,11,11.2,11.4);}
    private PriceForecast forecast(boolean available,double day3){
        return new PriceForecast.Result(available,new double[]{day3,day3,day3},
            new double[]{day3,day3,day3},new double[]{day3,day3,day3});
    }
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
        assertEquals("ХОРОШИЙ ЗАЗОР",RecommendationEngine.evaluate(18,good(),null,20).verdict);
    }
    @Test public void forecastDownsideDowngradesStrongMargin(){
        RecommendationEngine.Result r=RecommendationEngine.evaluate(20,good(),forecast(true,18),20);
        assertEquals("ЛУЧШЕ ПОДОЖДАТЬ",r.verdict);
        assertTrue(r.reason.contains("снижения"));
    }
    @Test public void positiveForecastDoesNotInventExtraConfidence(){
        assertEquals("ХОРОШИЙ ЗАЗОР",RecommendationEngine.evaluate(18,good(),forecast(true,25),20).verdict);
    }
}
