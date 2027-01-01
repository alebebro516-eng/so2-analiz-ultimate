package so2.app;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class So2AgentTest {
    private JSONArray portfolio() throws Exception {
        JSONArray a=new JSONArray();
        a.put(new JSONObject().put("name","AKR Tiger").put("price",12).put("buy",10).put("qty",2).put("target",13).put("updated",System.currentTimeMillis()));
        a.put(new JSONObject().put("name","M4 Night").put("price",8).put("buy",10).put("qty",1).put("target",8.3).put("updated",System.currentTimeMillis()-10L*24L*60L*60L*1000L));
        return a;
    }
    @Test public void summaryCalculatesPortfolioValueAndProfit() throws Exception {
        String s=So2Agent.summary(portfolio(),new JSONArray().put(new JSONObject().put("name","Knife")));
        assertTrue(s.contains("рыночная оценка 32.00 G"));
        assertTrue(s.contains("чистая выручка после комиссии 20% 25.60 G"));
        assertTrue(s.contains("вложено 30.00 G"));
        assertTrue(s.contains("чистый P/L -4.40 G"));
    }
    @Test public void insightsFlagLossTargetProximityAndOldPrices() throws Exception {
        String s=So2Agent.insights(portfolio(),new JSONArray()).toString();
        assertTrue(s.contains("убыточные позиции"));
        assertTrue(s.contains("Наибольший текущий убыток"));
        assertTrue(s.contains("пределах 5%"));
        assertTrue(s.contains("больше 7 дней"));
    }
    @Test public void stalePriceThresholdCanBeConfigured() throws Exception {
        String strict=So2Agent.insights(portfolio(),new JSONArray(),1).toString();
        String relaxed=So2Agent.insights(portfolio(),new JSONArray(),30).toString();
        assertTrue(strict.contains("ценам портфеля больше 1"));
        assertFalse(relaxed.contains("ценам портфеля больше"));
    }
    @Test public void targetProximityThresholdCanBeConfigured() throws Exception {
        String narrow=So2Agent.insights(portfolio(),new JSONArray(),7,3).toString();
        String wide=So2Agent.insights(portfolio(),new JSONArray(),7,10).toString();
        assertFalse(narrow.contains("пределах 3%"));
        assertTrue(wide.contains("пределах 10%"));
    }
    @Test public void riskAnswerUsesRealLineBreaks() throws Exception {
        String answer=So2Agent.answer("Какие риски?",portfolio(),new JSONArray());
        assertTrue(answer.contains("\n• "));
        assertFalse(answer.contains("\\\\n• "));
    }
    @Test public void answersDoNotPretendToHaveLiveQuotes() throws Exception {
        String s=So2Agent.answer("Что купить?",portfolio(),new JSONArray());
        assertTrue(s.contains("без актуальных рыночных данных"));
    }
    @Test public void nullCollectionsAreHandled() {
        assertNotNull(So2Agent.summary(null,null));
        assertFalse(So2Agent.insights(null,null).isEmpty());
    }
    @Test public void conversationalAgentHandlesGreetingAndHelp() {
        assertTrue(So2Agent.answer("Привет!",new JSONArray(),new JSONArray()).contains("Давай разберёмся"));
        String help=So2Agent.answer("Что ты умеешь?",new JSONArray(),new JSONArray());
        assertTrue(help.contains("без платной подписки"));
        assertTrue(help.contains("P/L"));
    }
    @Test public void conversationalAgentExplainsDataLimitsWhenAskedToBuy() {
        String answer=So2Agent.answer("Стоит ли купить?",new JSONArray(),new JSONArray());
        assertTrue(answer.contains("без актуальных рыночных данных"));
        assertTrue(answer.contains("скрин рынка"));
    }
    @Test public void conversationalAgentRespondsToThanks() {
        assertTrue(So2Agent.answer("Спасибо!",new JSONArray(),new JSONArray()).contains("Пожалуйста"));
    }

    @Test public void namedSkinProfitQuestionGetsItemSpecificAnswer() throws Exception {
        String answer=So2Agent.answer("Какая прибыль у AKR Tiger?",portfolio(),new JSONArray());
        assertTrue(answer.contains("AKR Tiger"));
        assertTrue(answer.contains("P/L без комиссии +4.00 G"));
        assertFalse(answer.contains("В портфеле: 2 позиции"));
    }

    @Test public void agentExplainsFixedGameFee() {
        String answer=So2Agent.answer("Как ты считаешь комиссию?",new JSONArray(),new JSONArray(),7,0);
        assertTrue(answer.contains("Чистая выручка"));
        assertTrue(answer.contains("фиксирована: 20%"));
    }

    @Test public void missingSavedPriceDoesNotInventLoss() throws Exception {
        JSONArray items=new JSONArray().put(new JSONObject().put("name","AKR Test").put("buy",10).put("qty",2));
        String answer=So2Agent.answer("Что с AKR Test?",items,new JSONArray());
        assertTrue(answer.contains("цена пока не указана"));
        assertFalse(answer.contains("P/L без комиссии"));
    }

    @Test public void gameFeeAlwaysRemainsTwentyPercent() throws Exception {
        String zero=So2Agent.answer("Что с AKR Tiger?",portfolio(),new JSONArray(),7,0);
        String high=So2Agent.answer("Что с AKR Tiger?",portfolio(),new JSONArray(),7,150);
        assertTrue(zero.contains("после комиссии 20.00%: выручка 19.20 G, P/L -0.80 G (-4.0%)"));
        assertTrue(high.contains("после комиссии 20.00%: выручка 19.20 G, P/L -0.80 G (-4.0%)"));
    }

    @Test public void answersSpecificSavedSkinQuestionWithoutClaimingLivePrice() throws Exception {
        String answer=So2Agent.answer("Что с AKR Tiger?",portfolio(),new JSONArray());
        assertTrue(answer.contains("AKR Tiger"));
        assertTrue(answer.contains("последняя сохранённая цена 12.00 G"));
        assertTrue(answer.contains("вложено 20.00 G"));
        assertTrue(answer.contains("оценка по сохранённой цене 24.00 G"));
        assertTrue(answer.contains("P/L без комиссии +4.00 G (+20.0%)"));
        assertTrue(answer.contains("после комиссии 20.00%: выручка 19.20 G, P/L -0.80 G (-4.0%)"));
        assertTrue(answer.contains("не текущая котировка"));
    }


    @Test public void summarySkipsMissingAndOutOfRangePortfolioValues() throws Exception {
        JSONArray items=new JSONArray()
            .put(new JSONObject().put("name","Missing price").put("price",0).put("buy",10).put("qty",1))
            .put(new JSONObject().put("name","Negative qty").put("price",20).put("buy",10).put("qty",-1))
            .put(new JSONObject().put("name","Huge value").put("price",1.0e15).put("buy",10).put("qty",1))
            .put(new JSONObject().put("name","Valid").put("price",10).put("buy",8).put("qty",2));
        String s=So2Agent.summary(items,new JSONArray());
        assertTrue(s.contains("В портфеле: 1 позиций"));
        assertTrue(s.contains("рыночная оценка 20.00 G"));
        assertTrue(s.contains("чистая выручка после комиссии 20% 16.00 G"));
        assertTrue(s.contains("чистый P/L +0.00 G"));
    }

    @Test public void insightsDoNotTreatMissingOrOutOfRangePricesAsProfit() throws Exception {
        JSONArray items=new JSONArray()
            .put(new JSONObject().put("name","Missing").put("price",0).put("buy",10).put("qty",1))
            .put(new JSONObject().put("name","Huge").put("price",1.0e15).put("buy",10).put("qty",1));
        String s=So2Agent.insights(items,new JSONArray()).toString();
        assertTrue(s.contains("не хватает корректной цены"));
        assertFalse(s.contains("Наибольший текущий убыток"));
        assertFalse(s.contains("сейчас в плюсе"));
    }

}
