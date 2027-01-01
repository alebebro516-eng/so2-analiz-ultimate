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
    @Test public void ignoresInvalidOffersAndUsesAvailableOffers() {
        assertEquals(11.5,MarketScreenshotParser.averageLowestFour(8,15,Double.NaN,-1),0.0001);
        assertTrue(Double.isNaN(MarketScreenshotParser.averageLowestFour(Double.NaN,0,-1)));
    }
    @Test public void rejectsNonPriceAndInvalidValues() {
        assertNull(MarketScreenshotParser.parsePrice("246268 шт."));
        assertNull(MarketScreenshotParser.parsePrice("0.00 G"));
        assertNull(MarketScreenshotParser.parsePrice("no price"));
    }
}
