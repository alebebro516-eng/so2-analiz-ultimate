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

    public static Double parsePrice(String text) {
        if (text == null) return null;
        Matcher m=DECIMAL.matcher(normalize(text));
        if (!m.find()) return null;
        try {
            double value=Double.parseDouble(m.group(1).replace(',','.'));
            return Double.isFinite(value) && value>0 && value<100000000d ? value : null;
        } catch (RuntimeException ignored) { return null; }
    }

    private static String normalize(String text) {
        return text.replaceAll("\\s+","").replace('O','0').replace('o','0');
    }
}
