package so2.app;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Locale;

/** On-device, deterministic portfolio analyst. It never invents market quotes. */
public final class So2Agent {
    private So2Agent() {}
    private static final double GAME_FEE_PERCENT=20.0;
    private static double number(JSONObject o,String key,double fallback){
        double v=o==null?fallback:o.optDouble(key,fallback);
        return Double.isNaN(v)||Double.isInfinite(v)?fallback:v;
    }
    public static String summary(JSONArray portfolio,JSONArray watchlist){
        double value=0,cost=0; int valid=0;
        if(portfolio!=null)for(int i=0;i<portfolio.length();i++){
            JSONObject o=portfolio.optJSONObject(i); if(o==null)continue;
            double q=number(o,"qty",1),p=number(o,"price",0),b=number(o,"buy",0);
            if(q<=0||q>1.0e6||p<=0||p>1.0e12||b<=0||b>1.0e12)continue; value+=p*q; cost+=b*q; valid++;
        }
        double netValue=value*(1.0-GAME_FEE_PERCENT/100.0); double pnl=netValue-cost; double pct=cost>0?pnl/cost*100.0:0;
        return String.format(Locale.US,"В портфеле: %d позиций · рыночная оценка %.2f G · чистая выручка после комиссии 20%% %.2f G · вложено %.2f G · чистый P/L %+.2f G (%+.1f%%). В избранном: %d. Цены основаны на твоих последних сохранённых значениях.",
            valid,value,netValue,cost,pnl,pct,watchlist==null?0:watchlist.length());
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
            if(b<=0||b>1.0e12||q<=0||q>1.0e6||p<=0||p>1.0e12){missing++;continue;}
            double pnl=(p*(1.0-GAME_FEE_PERCENT/100.0)-b)*q; totalPnl+=pnl;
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
    public static String answer(String question,JSONArray portfolio,JSONArray watchlist){
        return answer(question,portfolio,watchlist,7,20);
    }
    public static String answer(String question,JSONArray portfolio,JSONArray watchlist,int staleDays){
        return answer(question,portfolio,watchlist,staleDays,20);
    }
    public static String answer(String question,JSONArray portfolio,JSONArray watchlist,int staleDays,double feePercent){
        final double fee=20.0; // Game commission is fixed; ignore caller-supplied values.
        String q=question==null?"":question.toLowerCase(Locale.ROOT).trim();
        q=q.replace('ё','е');
        String base=summary(portfolio,watchlist);
        if(q.isEmpty())return "Я здесь. Напиши вопрос о портфеле, рисках, целях или сохранённых ценах.";
        if(q.matches(".*(привет|здравствуй|добрый день|доброе утро|добрый вечер|хай|hello|hi).*"))
            return "Привет! Давай разберёмся. Могу объяснить состояние портфеля, прибыль и убыток, риски, цели и свежесть записанных цен. Что посмотрим?";
        if(q.matches(".*(что умеешь|умеешь|помощь|как пользоваться|что можешь|команды|help).*"))
            return "Я могу:\n• посчитать состояние портфеля и P/L;\n• найти позиции с убытком и просроченными котировками;\n• проверить достижение и близость целей;\n• объяснить, каких данных не хватает.\n\nЯ работаю без платной подписки и интернета. Цены беру только из твоих записей.";
        String itemReply=answerForNamedItem(q,portfolio,watchlist,fee);
        if(itemReply!=null)return itemReply;
        if(q.contains("портф")||q.contains("прибыл")||q.contains("убыт")||q.contains("минус")||q.contains("в плюсе")||q.contains("p/l")||q.contains("pl")||q.contains("сколько заработал")||q.contains("сколько потерял")){
            ArrayList<String> list=insights(portfolio,watchlist,staleDays);StringBuilder b=new StringBuilder(base).append("\n\nЧто заметил:");
            for(String item:list)b.append("\n• ").append(item);
            b.append("\n\nВажно: это расчёт по последним сохранённым ценам, не по live-рынку.");
            return b.toString();
        }
        if(q.contains("риск")||q.contains("просад")||q.contains("опас")||q.contains("слаб")){
            ArrayList<String> list=insights(portfolio,watchlist,staleDays);StringBuilder b=new StringBuilder("Проверил сохранённые позиции. Вот на что обратить внимание:");
            for(String item:list)b.append("\n• ").append(item);
            b.append("\n\nСначала обнови устаревшие цены, затем оцени решение. Я не могу гарантировать будущую цену.");
            return b.toString();
        }
        if(q.contains("комисс")||q.contains("roi")||q.contains("окуп")||q.contains("рентаб")){
            return "Я считаю комиссию со стороны продажи. Чистая выручка = цена продажи × количество × (1 − комиссия / 100). Чистый P/L = чистая выручка − сумма покупки. В ответе по конкретному скину показываю результат и до комиссии, и после неё. Комиссия игры фиксирована: 20%.";
        }
        if(q.contains("свеж")||q.contains("давн")||q.contains("обнов")||q.contains("актуаль")){
            int old=0,unknown=0;long now=System.currentTimeMillis(),limit=Math.max(1,staleDays)*24L*60L*60L*1000L;
            if(portfolio!=null)for(int i=0;i<portfolio.length();i++){JSONObject o=portfolio.optJSONObject(i);if(o==null)continue;long t=o.optLong("updated",0);if(t<=0)unknown++;else if(t<=now&&now-t>limit)old++;}
            return "По портфелю: "+old+" цен старше "+Math.max(1,staleDays)+" дн.; "+unknown+" без даты обновления. Обнови их через экран предмета. Автоматического источника котировок пока нет.";
        }
        if(q.contains("цел")||q.contains("target")||q.contains("достиг")){
            int hits=0,defined=0;
            if(portfolio!=null)for(int i=0;i<portfolio.length();i++){JSONObject o=portfolio.optJSONObject(i);if(o==null)continue;double t=number(o,"target",0);if(t>0){defined++;if(number(o,"price",0)>=t)hits++;}}
            return "Цели заданы для "+defined+" позиций; достигнуты по сохранённым ценам: "+hits+". Если цель близко, сначала проверь свежесть котировки и комиссию.";
        }
        if(q.contains("избран")||q.contains("наблюд")||q.contains("watch"))
            return "В списке наблюдения "+(watchlist==null?0:watchlist.length())+" предметов. Я не получаю котировки автоматически — обновляй цену через экран Избранное.";
        if(q.contains("куп")||q.contains("прод")||q.contains("совет")||q.contains("что делать")||q.contains("стоит ли")){
            return "Я помогу сравнить цену, комиссию, запросы и твои цели, но не стану уверенно советовать покупку или продажу без актуальных рыночных данных.\n\n"+base+"\n\nПришли свежий скрин рынка в анализ — разберём цифры.";
        }
        if(q.contains("спасибо")||q.contains("понятно")||q.contains("ясно"))
            return "Пожалуйста! Если хочешь, можем пройтись по конкретной позиции или проверить расчёт ещё раз.";
        return "Понял вопрос, но пока не уверен, что именно нужно проверить. Попробуй спросить проще: «Как дела с портфелем?», «Какие риски?», «Какие цели достигнуты?» или «Какие цены устарели?».\n\n"+base;
    }
    private static String answerForNamedItem(String question,JSONArray portfolio,JSONArray watchlist,double feePercent){
        JSONArray[] sources={portfolio,watchlist};
        for(int s=0;s<sources.length;s++){
            JSONArray items=sources[s];if(items==null)continue;
            for(int i=0;i<items.length();i++){
                JSONObject o=items.optJSONObject(i);if(o==null)continue;
                String name=o.optString("name","").trim();
                if(name.length()<3||!question.contains(name.toLowerCase(Locale.ROOT)))continue;
                double price=number(o,"price",0),buy=number(o,"buy",0),qty=number(o,"qty",1),target=number(o,"target",0);
                StringBuilder b=new StringBuilder("По записи «").append(name).append("»: ");
                if(price>0)b.append("последняя сохранённая цена ").append(String.format(Locale.US,"%.2f",price)).append(" G");
                else b.append("цена пока не указана");
                if(buy>0&&qty>0&&price>0){
                    double pnl=(price-buy)*qty, invested=buy*qty, marketValue=price*qty, roi=(price-buy)/buy*100.0;
                    double netValue=price*(1.0-feePercent/100.0)*qty, netPnl=netValue-invested, netRoi=netPnl/invested*100.0;
                    b.append("; покупка ").append(String.format(Locale.US,"%.2f",buy)).append(" G за единицу")
                     .append("; вложено ").append(String.format(Locale.US,"%.2f",invested)).append(" G")
                     .append("; оценка по сохранённой цене ").append(String.format(Locale.US,"%.2f",marketValue)).append(" G")
                     .append("; P/L без комиссии ").append(String.format(Locale.US,"%+.2f",pnl)).append(" G (")
                     .append(String.format(Locale.US,"%+.1f",roi)).append("%)")
                     .append("; после комиссии ").append(String.format(Locale.US,"%.2f",feePercent)).append("%: выручка ")
                     .append(String.format(Locale.US,"%.2f",netValue)).append(" G, P/L ")
                     .append(String.format(Locale.US,"%+.2f",netPnl)).append(" G (")
                     .append(String.format(Locale.US,"%+.1f",netRoi)).append("%)");
                }
                if(target>0)b.append("; цель ").append(String.format(Locale.US,"%.2f",target)).append(" G");
                long updated=o.optLong("updated",0);
                if(updated>0)b.append("; запись обновлена ").append(Math.max(0,(System.currentTimeMillis()-updated)/86400000L)).append(" дн. назад");
                b.append(". Это сохранённые данные, не текущая котировка.");
                return b.toString();
            }
        }
        return null;
    }

}
