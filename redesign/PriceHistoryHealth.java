package so2.app;

import java.util.ArrayList;
import java.util.Collections;

/** Describes the freshness and short-term instability of locally observed prices. */
public final class PriceHistoryHealth {
    private PriceHistoryHealth() {}
    public static final class Result {
        public final int observations;
        public final long ageDays;
        public final double medianMovePercent, maxMovePercent;
        public final boolean stale, volatileMarket;
        Result(int n,long age,double median,double max,boolean old,boolean volatileNow){
            observations=n;ageDays=age;medianMovePercent=median;maxMovePercent=max;
            stale=old;volatileMarket=volatileNow;
        }
    }
    public static Result analyze(long[] timestamps,double[] prices,long nowMillis,int staleAfterDays){
        if(timestamps==null||prices==null||timestamps.length!=prices.length||nowMillis<=0)
            return new Result(0,-1,0,0,true,false);
        ArrayList<double[]> points=new ArrayList<>();
        for(int i=0;i<prices.length;i++){
            if(timestamps[i]>0&&timestamps[i]<=nowMillis&&Double.isFinite(prices[i])
                    &&prices[i]>0&&prices[i]<100000000d)
                points.add(new double[]{timestamps[i],prices[i]});
        }
        Collections.sort(points,(a,b)->Double.compare(a[0],b[0]));
        // Multiple imported records with the same timestamp are one observation, not extra history.
        ArrayList<double[]> unique=new ArrayList<>();
        for(double[] point:points){
            if(!unique.isEmpty()&&unique.get(unique.size()-1)[0]==point[0])
                unique.set(unique.size()-1,point);
            else unique.add(point);
        }
        if(unique.isEmpty())return new Result(0,-1,0,0,true,false);
        long age=Math.max(0,(long)((nowMillis-unique.get(unique.size()-1)[0])/86400000.0));
        ArrayList<Double> moves=new ArrayList<>();
        double max=0;
        for(int i=1;i<unique.size();i++){
            double previous=unique.get(i-1)[1],current=unique.get(i)[1];
            double move=Math.abs(current/previous-1.0)*100.0;
            if(Double.isFinite(move)){moves.add(move);max=Math.max(max,move);}
        }
        Collections.sort(moves);
        double median=0;
        if(!moves.isEmpty()){
            int middle=moves.size()/2;
            median=moves.size()%2==1?moves.get(middle):(moves.get(middle-1)+moves.get(middle))/2.0;
        }
        return new Result(unique.size(),age,median,max,age>Math.max(1,staleAfterDays),max>=30.0||median>=15.0);
    }
    public static String label(Result r){
        if(r==null||r.observations==0)return "НЕТ ИСТОРИИ";
        if(r.stale)return "ИСТОРИЯ УСТАРЕЛА";
        if(r.volatileMarket)return "ВЫСОКАЯ НЕСТАБИЛЬНОСТЬ";
        if(r.observations<5)return "МАЛО НАБЛЮДЕНИЙ";
        return "ИСТОРИЯ АКТУАЛЬНА";
    }
    public static String explanation(Result r){
        if(r==null||r.observations==0)return "Сначала сохрани несколько наблюдений цены.";
        if(r.stale)return "Последнее наблюдение старше заданного порога. Обнови цену перед решением.";
        if(r.volatileMarket)return "В истории есть резкие изменения. Не полагайся на одну текущую котировку.";
        if(r.observations<5)return "Наблюдений пока мало для уверенных выводов о динамике.";
        return "История свежая; это описание сохранённых наблюдений, а не гарантия будущей цены.";
    }
}
