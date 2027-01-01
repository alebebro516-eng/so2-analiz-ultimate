package so2.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class MarketScreenshotParserTest {
    @Test public void recognizesTopRequestPricesFromAllTenUserScreenshots() {
        double[] requests={6500.06,6585.85,5711.13,4811.01,4834.00,4700.00,4751.00,4063.44,3778.00,3860.00};
        for(double request:requests){
            assertEquals(request,MarketScreenshotParser.parsePrice(String.format(java.util.Locale.US,"%.2f G",request)),0.001);
            assertTrue(MarketScreenshotParser.isBuyRequestPrice(String.format(java.util.Locale.US,"%.2f G",request),.77f,.14f,.85f,.20f));
        }
    }
    @Test public void acceptsOfferPricesInRightHandRows() {
        assertTrue(MarketScreenshotParser.isSellerOfferPrice("4700.00 G",.77f,.43f,.86f,.49f));
        assertTrue(MarketScreenshotParser.isSellerOfferPrice("4 709.00 G",.76f,.54f,.87f,.60f));
    }
    @Test public void rejectsTopBuyOrderAndLeftSideNumbers() {
        assertFalse(MarketScreenshotParser.isSellerOfferPrice("3860.00 G",.77f,.13f,.86f,.19f));
        assertFalse(MarketScreenshotParser.isSellerOfferPrice("246268",.30f,.13f,.42f,.19f));
        assertFalse(MarketScreenshotParser.isSellerOfferPrice("4700.00 G",.20f,.43f,.31f,.49f));
    }
    @Test public void detectsTopRightBuyRequestSeparatelyFromSellerOffers() {
        assertTrue(MarketScreenshotParser.isBuyRequestPrice("3860.00 G",.77f,.13f,.86f,.19f));
        assertFalse(MarketScreenshotParser.isBuyRequestPrice("4700.00 G",.77f,.43f,.86f,.49f));
        assertFalse(MarketScreenshotParser.isBuyRequestPrice("3860.00 G",.20f,.13f,.31f,.19f));
    }
    @Test public void parsesPricesWithOcrSpacingAndConfusions() {
        assertEquals(4700.00,MarketScreenshotParser.parsePrice("4 7O0.00 G"),0.0001);
        assertEquals(4709.00,MarketScreenshotParser.parsePrice("4709,00 G"),0.0001);
    }
    @Test public void averagesFourCheapestOffersInsteadOfOnlyFirst() {
        assertEquals(14.25,MarketScreenshotParser.averageLowestFour(8,15,16,18),0.0001);
        assertEquals(11.4,MarketMath.netPrice(MarketScreenshotParser.averageLowestFour(8,15,16,18),20),0.0001);
    }
    @Test public void checksFourLowestOfferAveragesFromAllTenScreenshots() {
        double[][] offers={
            {4700,4709,4710,4715},
            {4720,4729,4730,4740},
            {4929,4929.99,4960,4961},
            {5300,5374,5375,5379.95},
            {5375,5384.90,5390,5400},
            {5555,5650,5666,5667},
            {6090,6100,6190,6198.99},
            {6790,6985,6987.50,6998},
            {7488.99,7489,7490,7491.80},
            {8100.88,8150,8388,8685}
        };
        double[] expected={
            4708.50,4729.75,4944.9975,5357.2375,5387.475,
            5634.50,6144.7475,6940.125,7489.9475,8330.97
        };
        for(int i=0;i<offers.length;i++)
            assertEquals("screenshot "+i,expected[i],MarketScreenshotParser.averageLowestFour(offers[i]),0.001);
    }
    @Test public void ignoresInvalidOffersAndUsesAvailableOffers() {
        assertEquals(11.5,MarketScreenshotParser.averageLowestFour(8,15,Double.NaN,-1),0.0001);
        assertTrue(Double.isNaN(MarketScreenshotParser.averageLowestFour(Double.NaN,0,-1)));
    }
    @Test public void rejectsNonPriceAndInvalidValues() {
        assertNull(MarketScreenshotParser.parsePrice("246268 шт."));
        assertNull(MarketScreenshotParser.parsePrice("0.00 G"));
        assertNull(MarketScreenshotParser.parsePrice("no price"));
        assertNull(MarketScreenshotParser.parsePrice("4700.00 G / 4800.00 G"));
        assertNull(MarketScreenshotParser.parsePrice("item4700.00 G"));
        assertNull(MarketScreenshotParser.parsePrice("-4700.00 G"));
        assertNull(MarketScreenshotParser.parsePrice("4700.00kg"));
        assertNull(MarketScreenshotParser.parsePrice("1234567.89 G"));
        assertNull(MarketScreenshotParser.parsePrice("4700.00G2"));
        assertNull(MarketScreenshotParser.parsePrice("4700.00Gx"));
        assertEquals(4700.00,MarketScreenshotParser.parsePrice("4700.00G"),0.0001);
        assertEquals(4700.00,MarketScreenshotParser.parsePrice("4700.00G"),0.0001);
        assertFalse(MarketScreenshotParser.isSellerOfferPrice("0.00 G",.77f,.43f,.86f,.49f));
        assertFalse(MarketScreenshotParser.isSellerOfferPrice("100000000.00 G",.77f,.43f,.86f,.49f));
    }

    @Test public void reportsOcrCoverageWithoutClaimingAccuracy() {
        assertEquals("ХОРОШИЙ ОБЪЁМ ДАННЫХ",MarketScreenshotParser.dataCoverage(4,true));
        assertEquals("СРЕДНИЙ ОБЪЁМ ДАННЫХ",MarketScreenshotParser.dataCoverage(2,false));
        assertEquals("МАЛО ДАННЫХ",MarketScreenshotParser.dataCoverage(1,true));
        assertEquals("НЕДОСТАТОЧНО ДАННЫХ",MarketScreenshotParser.dataCoverage(0,true));
        assertTrue(MarketScreenshotParser.dataCoverageNote(1,false).contains("одно предложение"));
        assertTrue(MarketScreenshotParser.dataCoverageNote(0,false).contains("не распознаны"));
        assertTrue(MarketScreenshotParser.dataCoverageNote(4,true).contains("проверь числа вручную"));
    }

}
