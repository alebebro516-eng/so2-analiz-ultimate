package so2.app;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Locale;

/** On-device, deterministic portfolio analyst. It never invents market quotes. */
public final class So2Agent {
    private So2Agent() {}
    private static double number(JSONObject o,String key,double fallback){
        double v=o==null?fallback:o.optDouble(key,fallback);
        return Double.isNaN(v)||Double.isInfinite(v)?fallback:v;
    }
    public static String summary(JSONArray portfolio,JSONArray watchlist){
        double value=0,cost=0; int valid=0;
        if(portfolio!=null)for(int i=0;i<portfolio.length();i++){
            JSONObject o=portfolio.optJSONObject(i); if(o==null)continue;
            double q=number(o,"qty",1),p=number(o,"price",0),b=number(o,"buy",0);
            if(q<=0||p<0||b<=0)continue; value+=p*q; cost+=b*q; valid++;
        }
        double pnl=value-cost; double pct=cost>0?pnl/cost*100.0:0;
        return String.format(Locale.US,"В портфеле: %d позиций · оценка %.2f · вложено %.2f · P/L %+.2f (%+.1f%%). В избранном: %d. Цены основаны на твоих последних сохранённых значениях.",
            valid,value,cost,pnl,pct,watchlist==null?0:watchlist.length());
    }
    public static ArrayList<String> insights(JSONArray portfolio,JSONArray watchlist){ return insights(portfolio,watchlist,7,5); }
    public static ArrayList<String> insights(JSONArray portfolio,JSONArray watchlist,int staleDays){ return insights(portfolio,watchlist,staleDays,5); }
    public static ArrayList<String> insights(JSONArray portfolio,JSONArray watchlist,int staleDays,int nearTargetPercent){
        ArrayList<String> out=new ArrayList<>(); int losses=0,hits=0,missing=0,nearTargets=0,stale=0,unknownAge=0;
        double totalPnl=0,largestLoss=0; String largestLossName="";
        long now=System.currentTimeMillis(), week=Math.max(1,staleDays)*24L*60L*60L*1000L;
        if(portfolio!=null)for(int i=0;i<portfolio.length();i++){
            JSONObject o=portfolio.optJSONObject(i); if(o==null)continue;
            String name=o.optString("name","Без названия");
            double p=number(o,"price",0),b=number(o,"buy",0),q=number(o,"qty",1),t=number(o,"target",0);
            long updated=o.optLong("updated",0);
            if(updated<=0)unknownAge++; else if(updated<=now && now-updated>week)stale++;
            if(b<=0||q<=0||p<=0){missing++;continue;}
            double pnl=(p-b)*q; totalPnl+=pnl;
            if(pnl<0){losses++;if(pnl<largestLoss){largestLoss=pnl;largestLossName=name;}}
            if(t>0&&p>=t){hits++;out.add(name+": достигнута целевая цена (по последней сохранённой котировке).");}
            else if(t>0&&p<t&&p>=t*(1.0-Math.max(1,Math.min(50,nearTargetPercent))/100.0))nearTargets++;
        }
        if(losses>0)out.add("Есть убыточные позиции: "+losses+". Проверь актуальность цен и размер риска.");
        if(!largestLossName.isEmpty())out.add("Наибольший текущий убыток: "+largestLossName+" ("+String.format(Locale.US,"%.2f",largestLoss)+").");
        if(nearTargets>0)out.add(nearTargets+" позиций находятся в пределах "+Math.max(1,Math.min(50,nearTargetPercent))+"% от целевой цены.");
        if(stale>0)out.add(stale+" ценам портфеля больше "+Math.max(1,staleDays)+" дней — обнови их перед решениями.");
        if(unknownAge>0)out.add("Для "+unknownAge+" позиций неизвестна дата обновления цены.");
        if(hits==0&&portfolio!=null&&portfolio.length()>0)out.add("Целевые цены пока не достигнуты или не заданы.");
        if(missing>0)out.add("Для "+missing+" позиций не хватает корректной цены для расчёта.");
        if(portfolio==null||portfolio.length()==0)out.add("Добавь активы в портфель — тогда я смогу считать P/L и отслеживать цели.");
        if(watchlist==null||watchlist.length()==0)out.add("Список наблюдения пуст. Добавь интересующие скины в Избранное.");
        if(out.isEmpty())out.add(totalPnl>=0?"По сохранённым ценам портфель сейчас в плюсе.":"По сохранённым ценам портфель сейчас в минусе.");
        return out;
    }
    public static String answer(String question,JSONArray portfolio,JSONArray watchlist){ return answer(question,portfolio,watchlist,7); }
    public static String answer(String question,JSONArray portfolio,JSONArray watchlist,int staleDays){
        String q=question==null?"":question.toLowerCase(Locale.ROOT);
        String base=summary(portfolio,watchlist);
        if(q.contains("портф")||q.contains("прибыл")||q.contains("убыт")||q.contains("p/l")||q.contains("pl")){
            ArrayList<String> list=insights(portfolio,watchlist,staleDays); StringBuilder b=new StringBuilder(base).append("\n\nЧто заметил:");
            for(String item:list)b.append("\n• ").append(item);
            return b.toString();
        }
        if(q.contains("риск")||q.contains("просад")) {
            ArrayList<String> list=insights(portfolio,watchlist); StringBuilder b=new StringBuilder("Проверка рисков по сохранённым данным:");
            for(String item:list)b.append("\n• ").append(item);
            return b.toString();
        }
        if(q.contains("свеж")||q.contains("давн")||q.contains("обнов")) {
            int old=0,unknown=0; long now=System.currentTimeMillis(),week=Math.max(1,staleDays)*24L*60L*60L*1000L;
            if(portfolio!=null)for(int i=0;i<portfolio.length();i++){JSONObject o=portfolio.optJSONObject(i);if(o==null)continue;long t=o.optLong("updated",0);if(t<=0)unknown++;else if(t<=now&&now-t>week)old++;}
            return "Проверка актуальности: "+old+" ценам больше "+Math.max(1,staleDays)+" дней; "+unknown+" без даты обновления. Обнови их вручную — автоматического источника котировок пока нет.";
        }
        if(q.contains("цел")||q.contains("target")){
            int hits=0,defined=0;
            if(portfolio!=null)for(int i=0;i<portfolio.length();i++){JSONObject o=portfolio.optJSONObject(i);if(o==null)continue;double t=number(o,"target",0);if(t>0){defined++;if(number(o,"price",0)>=t)hits++;}}
            return "Цели заданы для "+defined+" позиций; достигнуты по сохранённым ценам: "+hits+". Это проверка твоих записей, а не live-цены.";
        }
        if(q.contains("избран")||q.contains("наблюд")||q.contains("watch")){
            return "В списке наблюдения "+(watchlist==null?0:watchlist.length())+" предметов. Я не получаю котировки автоматически — обновляй цену через экран Избранное.";
        }
        if(q.contains("куп")||q.contains("прод")||q.contains("совет")||q.contains("что делать")){
            return "Я не буду выдавать сигнал покупки или продажи без проверенной рыночной истории. Могу оценить сохранённую цену, комиссию, P/L и расстояние до твоей цели.\n\n"+base;
        }
        return "Я могу разобрать портфель, прибыль/убыток, целевые цены и список наблюдения.\n\n"+base+"\n\nСпроси, например: «Как дела с портфелем?» или «Какие цели достигнуты?»";
    }
}
