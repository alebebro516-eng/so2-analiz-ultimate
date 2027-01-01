package so2.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class MarketMathTest {
    @Test public void acceptsValidInputs() {
        assertTrue(MarketMath.validInputs(12.5,10,2,15,5));
    }
    @Test public void rejectsInvalidAndNonFiniteInputs() {
        assertFalse(MarketMath.validInputs(0,10,1,0,0));
        assertFalse(MarketMath.validInputs(10,10,0,0,0));
        assertFalse(MarketMath.validInputs(10,10,1,0,100));
        assertFalse(MarketMath.validInputs(Double.NaN,10,1,0,0));
        assertFalse(MarketMath.validInputs(10,10,1,0,Double.POSITIVE_INFINITY));
        assertFalse(MarketMath.validInputs(1.0e13,10,1,0,0));
        assertFalse(MarketMath.validInputs(10,10,1.0e7,0,0));
    }
    @Test public void appliesFeeBeforeProfit() {
        assertEquals(9.5,MarketMath.netPrice(10,5),0.000001);
    }
    @Test public void computesPercentAndPortfolioProfit() {
        assertEquals(25.0,MarketMath.percentChange(12.5,10),0.000001);
        assertEquals(5.0,MarketMath.totalPnl(12.5,10,2),0.000001);
    }
    @Test public void calculatesMaximumEntryPriceForTargetNetProfit() {
        assertEquals(9.090909,MarketMath.maxBuyPriceForNetProfit(12.5,20,10),0.00001);
        assertEquals(0.0,MarketMath.maxBuyPriceForNetProfit(12.5,100,10),0.0);
        assertEquals(0.0,MarketMath.maxBuyPriceForNetProfit(12.5,20,-1),0.0);
    }

    @Test public void fixedGameCommissionLeavesEightyPercentOfSalePrice() {
        assertEquals(80.0,MarketMath.netPrice(100.0,20.0),0.000001);
        assertEquals(0.0,MarketMath.totalPnl(MarketMath.netPrice(100.0,20.0),80.0,1.0),0.000001);
        assertEquals(10.0,MarketMath.totalPnl(MarketMath.netPrice(100.0,20.0),70.0,1.0),0.000001);
    }

    @Test public void zeroBuyPriceHasNoPercentChange() {
        assertEquals(0.0,MarketMath.percentChange(12,0),0.0);
    }

    @Test public void calculatesBreakEvenSalePriceAfterGameFee() {
        assertEquals(12.5,MarketMath.breakEvenSellPrice(10,20),0.000001);
        assertEquals(0.0,MarketMath.breakEvenSellPrice(0,20),0.0);
        assertEquals(0.0,MarketMath.breakEvenSellPrice(10,100),0.0);
    }

    @Test public void calculatesNetProfitForMultipleAndFractionalItems() {
        assertEquals(30.0,MarketMath.totalPnl(MarketMath.netPrice(50.0,20.0),30.0,3.0),0.000001);
        assertEquals(5.0,MarketMath.totalPnl(MarketMath.netPrice(25.0,20.0),15.0,1.0),0.000001);
    }

    @Test public void breakEvenAndZeroTargetEntryPriceAreConsistent() {
        double netAtBreakEven = MarketMath.netPrice(MarketMath.breakEvenSellPrice(80.0,20.0),20.0);
        assertEquals(80.0,netAtBreakEven,0.000001);
        assertEquals(80.0,MarketMath.maxBuyPriceForNetProfit(100.0,20.0,0.0),0.000001);
    }

}
