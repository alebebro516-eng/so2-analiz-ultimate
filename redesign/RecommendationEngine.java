package so2.app;

/** Explainable conservative decision support; never treats a forecast as certainty. */
public final class RecommendationEngine {
    private RecommendationEngine() {}
    public static final class Result {
        public final String verdict, reason;
        public final int level;
        Result(String verdict,String reason,int level){this.verdict=verdict;this.reason=reason;this.level=level;}
    }

    public static Result evaluate(double netMarginPercent, MarketIntelligence.Result market,
                                  PriceForecast.Result forecast, double currentExitPrice) {
        if(!Double.isFinite(netMarginPercent)||!Double.isFinite(currentExitPrice)||currentExitPrice<=0)
            return new Result("НЕДОСТАТОЧНО ДАННЫХ","Нет корректной цены или расчёта чистого зазора.",0);
        if(market==null||market.count<4)
            return new Result("НЕ СПЕШИ — МАЛО ДАННЫХ","Нужно минимум четыре предложения продавцов для первичной оценки.",0);
        if(market.suspiciousCount>0||market.spreadPercent>25.0)
            return new Result("ПРОВЕРЬ ЦЕНЫ","Выборка содержит выбросы или большой разброс. Проверь предложения вручную.",0);
        if(netMarginPercent<5.0)
            return new Result("НЕ СТОИТ ПОКА","Чистый зазор меньше 5% — небольшой запас может исчезнуть из-за изменения рынка.",0);
        if(netMarginPercent<15.0)
            return new Result("ЛУЧШЕ ПОДОЖДАТЬ","Зазор положительный, но ниже консервативного порога 15%.",1);
        if(forecast!=null&&forecast.available&&forecast.day3<currentExitPrice*0.95)
            return new Result("ЛУЧШЕ ПОДОЖДАТЬ","Модель видит риск снижения цены за 3 дня более чем на 5%. Прогноз не гарантирован.",1);
        return new Result("ХОРОШИЙ ЗАЗОР","Выборка прошла базовую проверку, чистый зазор не ниже 15%. Это не гарантия исполнения.",2);
    }
}
