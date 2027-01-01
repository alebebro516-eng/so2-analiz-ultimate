package so2.app;

import java.util.ArrayList;
import java.util.Collections;

/** Robust market-sample diagnostics for seller offers. */
public final class MarketIntelligence {
    private MarketIntelligence() {}

    public static final class Result {
        public final int count;
        public final double median, minimum, maximum, spreadPercent;
        public final int suspiciousCount;
        public final boolean enoughData;
        Result(int count,double median,double minimum,double maximum,double spreadPercent,int suspiciousCount) {
            this.count=count; this.median=median; this.minimum=minimum; this.maximum=maximum;
            this.spreadPercent=spreadPercent; this.suspiciousCount=suspiciousCount;
            this.enoughData=count>=4;
        }
    }

    /** Filters invalid values and flags prices far from the median; never silently removes them. */
    public static Result analyze(double... offers) {
        ArrayList<Double> values=new ArrayList<>();
        if(offers!=null) for(double p:offers)
            if(Double.isFinite(p)&&p>0&&p<100000000d) values.add(p);
        if(values.isEmpty()) return new Result(0,0,0,0,0,0);
        Collections.sort(values);
        int n=values.size();
        double median=n%2==1?values.get(n/2):(values.get(n/2-1)+values.get(n/2))/2.0;
        double min=values.get(0), max=values.get(n-1);
        int suspicious=0;
        for(double p:values) if(p<median*0.65||p>median*1.55) suspicious++;
        return new Result(n,median,min,max,(max-min)/median*100.0,suspicious);
    }

    public static String qualityLabel(Result r) {
        if(r==null||r.count==0) return "НЕТ ДАННЫХ";
        if(r.count<4) return "МАЛАЯ ВЫБОРКА";
        if(r.suspiciousCount>0) return "ЕСТЬ ВЫБРОСЫ";
        if(r.spreadPercent>25.0) return "ВЫСОКИЙ РАЗБРОС";
        return "СТАБИЛЬНАЯ ВЫБОРКА";
    }

    public static String explanation(Result r) {
        if(r==null||r.count==0) return "Нет корректных цен продавцов.";
        if(r.count<4) return "Найдено "+r.count+" цен. Для устойчивой оценки нужно минимум четыре предложения.";
        if(r.suspiciousCount>0) return "Есть "+r.suspiciousCount+" подозрительных ценовых выброса относительно медианы. Проверь их вручную.";
        if(r.spreadPercent>25.0) return "Цены заметно расходятся. Не считай среднее гарантированной ценой продажи.";
        return "Цены в выборке относительно близки. Это снимок рынка, а не гарантия сделки.";
    }
}
