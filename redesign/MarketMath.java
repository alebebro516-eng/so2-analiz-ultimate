package so2.app;

public final class MarketMath {
    private MarketMath() {}

    public static boolean validInputs(double price,double buy,double quantity,double target,double fee) {
        return Double.isFinite(price) && Double.isFinite(buy) && Double.isFinite(quantity)
            && Double.isFinite(target) && Double.isFinite(fee)
            && price>0 && buy>=0 && quantity>0 && target>=0 && fee>=0 && fee<100;
    }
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
