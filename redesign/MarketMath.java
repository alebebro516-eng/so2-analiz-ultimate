package so2.app;

public final class MarketMath {
    private MarketMath() {}

    public static boolean validInputs(double price,double buy,double quantity,double target,double fee) {
        return finite(price) && finite(buy) && finite(quantity)
            && finite(target) && finite(fee)
            && price>0 && price<=1.0e12 && buy>=0 && buy<=1.0e12\n            && quantity>0 && quantity<=1.0e6 && target>=0 && target<=1.0e12\n            && fee>=0 && fee<100;
    }
    private static boolean finite(double value) { return !Double.isNaN(value) && !Double.isInfinite(value); }
    public static double netPrice(double price,double feePercent) {
        return price*(1-feePercent/100.0);
    }
    public static double percentChange(double netPrice,double buyPrice) {
        return buyPrice>0 ? (netPrice-buyPrice)/buyPrice*100.0 : 0.0;
    }
    public static double totalPnl(double netPrice,double buyPrice,double quantity) {
        return (netPrice-buyPrice)*quantity;
    }
}
