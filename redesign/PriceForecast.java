package so2.app;

import java.util.ArrayList;
import java.util.Collections;

/** Robust damped exponential trend forecast; deliberately refuses short histories. */
public final class PriceForecast {
    private PriceForecast() {}
    public static final class Result {
        public final boolean available;
        public final double day1,day3,day7,low1,low3,low7,high1,high3,high7;
        Result(boolean ok,double[] p,double[] lo,double[] hi){
            available=ok;day1=p[0];day3=p[1];day7=p[2];
            low1=lo[0];low3=lo[1];low7=lo[2];
            high1=hi[0];high3=hi[1];high7=hi[2];
        }
    }
    public static Result calculate(long[] timestamps,double[] prices){
        ArrayList<double[]> pts=new ArrayList<>();
        if(timestamps==null||prices==null||timestamps.length!=prices.length)return empty();
        for(int i=0;i<prices.length;i++){
            if(timestamps[i]>0 && finite(prices[i]) && prices[i]>0)
                pts.add(new double[]{timestamps[i]/86400000.0,Math.log(prices[i])});
        }
        if(pts.size()<5)return empty();
        Collections.sort(pts,(a,b)->Double.compare(a[0],b[0]));
        if(pts.get(pts.size()-1)[0]-pts.get(0)[0]<1.0)return empty();
        ArrayList<Double> slopes=new ArrayList<>();
        for(int i=0;i<pts.size();i++)for(int j=i+1;j<pts.size();j++){
            double dt=pts.get(j)[0]-pts.get(i)[0];
            if(dt>0)slopes.add((pts.get(j)[1]-pts.get(i)[1])/dt);
        }
        if(slopes.isEmpty())return empty();
        Collections.sort(slopes);
        double slope=slopes.get(slopes.size()/2);
        double latestTime=pts.get(pts.size()-1)[0], latestLog=pts.get(pts.size()-1)[1];
        ArrayList<Double> residuals=new ArrayList<>();
        for(double[] p:pts)residuals.add(Math.abs(p[1]-(latestLog+slope*(p[0]-latestTime))));
        Collections.sort(residuals);
        double mad=residuals.get(residuals.size()/2);
        double[] days={1,3,7},pred=new double[3],low=new double[3],high=new double[3];
        for(int i=0;i<3;i++){
            double h=days[i];
            // Exponential trend with a three-day damping constant avoids runaway extrapolation.
            double drift=slope*3.0*(1.0-Math.exp(-h/3.0));
            pred[i]=Math.exp(latestLog+drift);
            double spread=Math.max(0.015,1.4826*mad)*Math.sqrt(1.0+h/3.0);
            low[i]=Math.exp(latestLog+drift-spread);
            high[i]=Math.exp(latestLog+drift+spread);
        }
        return new Result(true,pred,low,high);
    }
    private static Result empty(){return new Result(false,new double[3],new double[3],new double[3]);}
    private static boolean finite(double x){return !Double.isNaN(x)&&!Double.isInfinite(x);}
}
