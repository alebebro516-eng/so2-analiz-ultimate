package so2.app;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Geometry-aware parser for Standoff 2 market-list screenshots. */
public final class MarketScreenshotParser {
    private static final Pattern DECIMAL = Pattern.compile("(\\d{1,6}[.,]\\d{1,4})");
    private MarketScreenshotParser() {}

    public static boolean isSellerOfferPrice(String text,float left,float top,float right,float bottom) {
        if (text == null || !DECIMAL.matcher(normalize(text)).find()) return false;
        float centerX=(left+right)/2f;
        float centerY=(top+bottom)/2f;
        // The seller rows occupy the right-hand price column below the market header.
        return centerX >= 0.70f && centerY >= 0.30f && centerY <= 0.90f;
    }

    /** The top-right price above the seller rows is the highest active buy request. */
    public static boolean isBuyRequestPrice(String text,float left,float top,float right,float bottom) {
        if (parsePrice(text)==null) return false;
        float centerX=(left+right)/2f;
        float centerY=(top+bottom)/2f;
        return centerX>=0.68f && centerY>=0.08f && centerY<=0.25f;
    }

    public static Double parsePrice(String text) {
        if (text == null) return null;
        Matcher m=DECIMAL.matcher(normalize(text));
        if (!m.find()) return null;
        try {
            double value=Double.parseDouble(m.group(1).replace(',','.'));
            return Double.isFinite(value) && value>0 && value<100000000d ? value : null;
        } catch (RuntimeException ignored) { return null; }
    }

    /** Average of up to the four cheapest valid seller offers. */
    public static double averageLowestFour(double... prices) {
        if(prices==null || prices.length==0) return Double.NaN;
        java.util.ArrayList<Double> valid=new java.util.ArrayList<>();
        for(double price:prices) {
            if(Double.isFinite(price) && price>0 && price<100000000d) valid.add(price);
        }
        if(valid.isEmpty()) return Double.NaN;
        java.util.Collections.sort(valid);
        int count=Math.min(4,valid.size());
        double sum=0;
        for(int i=0;i<count;i++) sum+=valid.get(i);
        return sum/count;
    }

    private static String normalize(String text) {
        return text.replaceAll("\\s+","").replace('O','0').replace('o','0');
    }
}
