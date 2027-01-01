package so2.app;

public final class MarketMath {
    private MarketMath() {}

    public static boolean validInputs(double price,double buy,double quantity,double target,double fee) {
        return finite(price) && finite(buy) && finite(quantity)
            && finite(target) && finite(fee)
            && price>0 && price<=1.0e12 && buy>=0 && buy<=1.0e12
            && quantity>0 && quantity<=1.0e6 && target>=0 && target<=1.0e12
            && fee>=0 && fee<100;
    }
    private static boolean finite(double value) { return !Double.isNaN(value) && !Double.isInfinite(value); }
    public static double netPrice(double price,double feePercent) {
        return price*(1-feePercent/100.0);
    }
    /** Gross sale price required to recover the buy price after the fixed fee. */
    public static double breakEvenSellPrice(double buyPrice,double feePercent) {
        if(!finite(buyPrice)||!finite(feePercent)||buyPrice<=0||feePercent<0||feePercent>=100)return 0.0;
        return buyPrice/(1.0-feePercent/100.0);
    }
    /** Maximum entry price that preserves the requested net return after fees. */
    public static double maxBuyPriceForNetProfit(double sellPrice,double feePercent,double targetProfitPercent) {
        if(!finite(sellPrice)||!finite(feePercent)||!finite(targetProfitPercent)||sellPrice<=0||feePercent<0||feePercent>=100||targetProfitPercent<0)return 0.0;
        return netPrice(sellPrice,feePercent)/(1.0+targetProfitPercent/100.0);
    }
    public static double percentChange(double netPrice,double buyPrice) {
        return buyPrice>0 ? (netPrice-buyPrice)/buyPrice*100.0 : 0.0;
    }
    public static double totalPnl(double netPrice,double buyPrice,double quantity) {
        return (netPrice-buyPrice)*quantity;
    }
}
