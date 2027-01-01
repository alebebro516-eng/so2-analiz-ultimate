package so2.app;

import android.graphics.drawable.GradientDrawable;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import java.io.InputStream;
import java.io.OutputStream;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Path;
import android.graphics.RectF;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.app.AlertDialog;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import android.text.InputType;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Main extends Activity {
    private static final double GAME_FEE_PERCENT=20.0;
    private static final int BG=0xFF080B14, PANEL=0xFF111827, PANEL2=0xFF151F33,
        CYAN=0xFF4DE7F5, PURPLE=0xFF9B72FF, MUTED=0xFF91A0B8,
        WHITE=0xFFF2F6FF, GREEN=0xFF55D6A4, RED=0xFFFF6B82;
    private LinearLayout root, body, nav;
    private SharedPreferences prefs;
    private int tab=0;
    private EditText skinField, priceField, buyField, qtyField, targetField, feeField;
    private TextView signalText, pnlText;
    private String lastSkin="";
    private Uri screenshotPreviewUri;
    private double lastPrice=0;
    private String formSkin="", formPrice="", formBuy="", formQty="1", formTarget="", formFee="20";
    private double[] lastOcrPrices;
    private double[] lastMarketOffers;
    private double lastMarketAverage=0, lastMarketLowest=0, lastMarketBuyRequest=0;
    private int lastMarketOfferCount=0;
    private boolean marketScreenshotMode=false;
    private static final int PICK_SCREENSHOT=4102, EXPORT_PORTFOLIO=4103, EXPORT_BACKUP=4104, IMPORT_BACKUP=4105;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        prefs=getSharedPreferences("so2_neon_market",MODE_PRIVATE);
        restoreSession();
        showApp();
    }

    private void restoreSession(){
        formSkin=prefs.getString("form_skin","");
        formPrice=prefs.getString("form_price","");
        formBuy=prefs.getString("form_buy","");
        formQty=prefs.getString("form_qty","1");
        formTarget=prefs.getString("form_target","");
        formFee="20";
        lastSkin=prefs.getString("last_skin","");
        try{lastPrice=Double.parseDouble(prefs.getString("last_price","0"));}catch(Exception ignored){lastPrice=0;}
        if(lastPrice<=0)lastSkin="";
    }
    @Override protected void onPause(){
        super.onPause();
        if(prefs!=null){
            captureAnalysisInputs();
            prefs.edit().putString("form_skin",formSkin).putString("form_price",formPrice)
                .putString("form_buy",formBuy).putString("form_qty",formQty)
                .putString("form_target",formTarget).putString("form_fee","20").apply();
        }
    }

    private int dp(float v){ return (int)(v*getResources().getDisplayMetrics().density+.5f); }
    private LinearLayout column(){ LinearLayout l=new LinearLayout(this); l.setOrientation(1); return l; }
    private LinearLayout row(){ LinearLayout l=new LinearLayout(this); l.setOrientation(0); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private GradientDrawable bg(int color,int stroke,int radius){
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius));
        if(stroke!=0)d.setStroke(dp(1),stroke); return d;
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL); if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }
    private void pad(View v,int a,int b,int c,int d){v.setPadding(dp(a),dp(b),dp(c),dp(d));}
    private void gap(LinearLayout l,int h){View v=new View(this); l.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    private void showApp(){
        root=column(); root.setBackgroundColor(BG);
        LinearLayout header=row(); pad(header,20,16,20,10);
        TextView logo=text("SO2",24,CYAN,true); header.addView(logo,lp(-2,42));
        TextView name=text("  ANALIZ",18,WHITE,true); header.addView(name);
        View spacer=new View(this); header.addView(spacer,new LinearLayout.LayoutParams(0,1,1));
        TextView live=text("●  LOCAL DATA",10,MUTED,true); header.addView(live);
        TextView settings=text("  ⚙",22,CYAN,true); header.addView(settings); settings.setOnClickListener(v->openSettings());
        root.addView(header);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        body=column(); pad(body,18,8,18,22); scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        nav=row(); nav.setBackground(bg(0xFF0D1422,0xFF1E2A40,0)); pad(nav,8,8,8,8);
        root.addView(nav,lp(-1,66));
        setContentView(root);
        render();
    }
    private void card(LinearLayout parent,View child){
        LinearLayout wrap=column(); wrap.setBackground(bg(PANEL,0xFF25334B,18)); pad(wrap,16,15,16,15);
        wrap.addView(child,new LinearLayout.LayoutParams(-1,-2)); parent.addView(wrap,lp(-1,-2)); gap(parent,12);
    }
    private void label(LinearLayout p,String s){TextView t=text(s,11,MUTED,true); p.addView(t); gap(p,6);}
    private EditText field(LinearLayout p,String hint,boolean decimal){
        EditText e=new EditText(this); e.setSingleLine(true); e.setTextSize(15); e.setTextColor(WHITE);
        e.setHintTextColor(0xFF62728D); e.setHint(hint); e.setSelectAllOnFocus(false);
        e.setInputType(decimal?InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED:InputType.TYPE_CLASS_TEXT);
        e.setBackground(bg(PANEL2,0xFF2A3B56,12)); pad(e,13,1,13,1);
        p.addView(e,lp(-1,48)); gap(p,10); return e;
    }
    private void button(LinearLayout p,String title,int color,Runnable action){
        TextView b=text(title,13,BG,true); b.setGravity(Gravity.CENTER); b.setBackground(bg(color,0,13));
        p.addView(b,lp(-1,48)); b.setOnClickListener(v->action.run()); gap(p,8);
    }
    private void render(){
        body.removeAllViews(); nav.removeAllViews();
        if(tab==0) dashboard(); else if(tab==1) analytics(); else if(tab==2) portfolio(); else watchlist();
        String[] labels={"⌂\nГлавная","⌁\nАнализ","▤\nПортфель","☆\nИзбранное"};
        for(int i=0;i<4;i++){ final int n=i; LinearLayout item=column(); item.setGravity(Gravity.CENTER);
            TextView t=text(labels[i],11,i==tab?CYAN:MUTED,true); t.setGravity(Gravity.CENTER);
            item.addView(t,lp(-1,48)); nav.addView(item,new LinearLayout.LayoutParams(0,-1,1));
            item.setOnClickListener(v->{if(tab==1)captureAnalysisInputs();tab=n;render();}); }
    }
    private void heading(String eyebrow,String title,String sub){
        TextView e=text(eyebrow,10,CYAN,true); body.addView(e); gap(body,5);
        TextView t=text(title,26,WHITE,true); body.addView(t); gap(body,5);
        TextView s=text(sub,12,MUTED,false); body.addView(s); gap(body,18);
    }

    private void openSettings(){
        LinearLayout panel=column(); pad(panel,18,8,18,4);
        panel.addView(text("ПЕРСОНАЛИЗАЦИЯ АНАЛИТИКИ",10,CYAN,true)); gap(panel,8);
        panel.addView(text("Через сколько дней без обновления считать цену устаревшей?",12,WHITE,false)); gap(panel,6);
        Spinner stale=new Spinner(this);
        String[] choices={"1 день","3 дня","7 дней","14 дней","30 дней"};
        stale.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,choices));
        int[] days={1,3,7,14,30}; int selected=2, saved=prefs.getInt("stale_days",7);
        for(int i=0;i<days.length;i++)if(days[i]==saved)selected=i;
        stale.setSelection(selected); panel.addView(stale,lp(-1,48)); gap(panel,12);
        panel.addView(text("За сколько процентов до цели предупреждать о приближении?",12,WHITE,false)); gap(panel,6);
        Spinner near=new Spinner(this);
        String[] nearChoices={"3%","5%","10%","15%"};
        near.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,nearChoices));
        int[] nearValues={3,5,10,15}; int nearSelected=1, nearSaved=prefs.getInt("near_target_percent",5);
        for(int i=0;i<nearValues.length;i++)if(nearValues[i]==nearSaved)nearSelected=i;
        near.setSelection(nearSelected); panel.addView(near,lp(-1,48)); gap(panel,12);
        panel.addView(text("Пороги применяются к предупреждениям Copilot. Данные и настройки остаются на устройстве.",11,MUTED,false));
        new AlertDialog.Builder(this).setTitle("SO2 • Настройки").setView(panel)
            .setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,w)->{
                prefs.edit().putInt("stale_days",days[stale.getSelectedItemPosition()]).putInt("near_target_percent",nearValues[near.getSelectedItemPosition()]).apply();
                render(); toast("Настройки сохранены");
            }).show();
    }

    private void dashboard(){
        heading("MARKET INTELLIGENCE  /  01","Твой рынок скинов","Анализируй цены. Следи за риском. Решай сам.");
        LinearLayout hero=column(); hero.setBackground(bg(0xFF131C31,0xFF38506F,20)); pad(hero,18,18,18,18);
        TextView tag=text("SO2  •  ANALYTICS TERMINAL",10,CYAN,true); hero.addView(tag); gap(hero,12);
        hero.addView(text("Покупай осознанно.",22,WHITE,true)); gap(hero,6);
        hero.addView(text("Загружай цену вручную или добавляй предмет в наблюдение. Никаких выдуманных котировок.",12,MUTED,false));
        gap(hero,16); button(hero,"ОТКРЫТЬ АНАЛИЗ  →",CYAN,()->{tab=1;render();});
        body.addView(hero,lp(-1,-2)); gap(body,16);
        rowMetric("В ИЗБРАННОМ",String.valueOf(readArray("watchlist").length()),PURPLE,
                  "В ПОРТФЕЛЕ",String.valueOf(readArray("portfolio").length()),CYAN);
        agentCard();
        heading("QUICK ACCESS","Последние действия","Твои локальные записи на этом устройстве.");
        if(readArray("watchlist").length()==0){
            empty("Пока список пуст","Добавь скин в анализе — он появится здесь.");
        } else {
            JSONArray a=readArray("watchlist");
            for(int i=Math.max(0,a.length()-3);i<a.length();i++){JSONObject o=a.optJSONObject(i); if(o!=null) itemCard(o,false);}
        }
    }
    private void agentCard(){
        LinearLayout c=column(); c.setBackground(bg(0xFF111D30,0xFF42617F,18)); pad(c,16,15,16,15);
        LinearLayout top=row(); top.addView(text("SO2 COPILOT",10,CYAN,true));
        View sp=new View(this); top.addView(sp,new LinearLayout.LayoutParams(0,1,1)); top.addView(text("LOCAL AI",9,PURPLE,true)); c.addView(top); gap(c,9);
        c.addView(text("Персональный аналитик портфеля",17,WHITE,true)); gap(c,6);
        c.addView(text(So2Agent.summary(readArray("portfolio"),readArray("watchlist")),12,MUTED,false)); gap(c,10);
        java.util.ArrayList<String> insights=So2Agent.insights(readArray("portfolio"),readArray("watchlist"),prefs.getInt("stale_days",7),prefs.getInt("near_target_percent",5));
        for(int i=0;i<Math.min(2,insights.size());i++){c.addView(text("• "+insights.get(i),11,i==0?WHITE:MUTED,false));gap(c,5);}
        button(c,"ОБСУДИТЬ С АГЕНТОМ  →",PURPLE,()->openAgentDialog()); body.addView(c,lp(-1,-2)); gap(body,16);
    }
    private void openAgentDialog(){
        LinearLayout panel=column(); pad(panel,14,8,14,8);
        TextView intro=text("Я работаю офлайн и бесплатно. Могу объяснять портфель, расчёты, риски и цели. Использую только сохранённые данные — не выдаю их за live-котировки.",11,MUTED,false);
        panel.addView(intro); gap(panel,8);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(false);
        LinearLayout transcript=column(); pad(transcript,2,4,2,4);
        scroll.addView(transcript,new ScrollView.LayoutParams(-1,-2));
        panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        appendAgentMessage(transcript,"SO2 Copilot","Привет! Я на связи. Спроси о портфеле, рисках, целях или конкретном расчёте. Например: «Почему я в минусе?»",false);
        EditText question=new EditText(this); question.setSingleLine(false); question.setMinLines(1); question.setMaxLines(3);
        question.setTextColor(WHITE); question.setHintTextColor(MUTED); question.setHint("Напиши сообщение…");
        question.setBackground(bg(PANEL2,0xFF2A3B56,12)); pad(question,12,8,12,8); gap(panel,8); panel.addView(question,lp(-1,-2));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("SO2 Copilot • чат").setView(panel)
            .setNegativeButton("Закрыть",null).setPositiveButton("Отправить",null).create();
        dialog.setOnShowListener(d->{
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                String q=question.getText().toString().trim();
                if(q.isEmpty()){question.setError("Напиши сообщение");return;}
                appendAgentMessage(transcript,"Ты",q,true);
                String reply=So2Agent.answer(q,readArray("portfolio"),readArray("watchlist"),prefs.getInt("stale_days",7),GAME_FEE_PERCENT);
                appendAgentMessage(transcript,"SO2 Copilot",reply,false);
                question.setText("");
                scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
            });
        });
        dialog.show();
        dialog.getWindow().setLayout(-1,Math.min(dp(680),getResources().getDisplayMetrics().heightPixels-dp(100)));
    }
    private void appendAgentMessage(LinearLayout transcript,String author,String message,boolean user){
        LinearLayout bubble=column();
        bubble.setBackground(bg(user?0xFF202D49:PANEL, user?0xFF485B83:0xFF315D78,14));
        pad(bubble,11,9,11,9);
        bubble.addView(text(author,10,user?CYAN:PURPLE,true)); gap(bubble,4);
        bubble.addView(text(message,13,WHITE,false));
        LinearLayout.LayoutParams params=lp(-1,-2);
        params.bottomMargin=dp(7);
        transcript.addView(bubble,params);
    }
    private void rowMetric(String a,String av,int ac,String b,String bv,int bc){
        LinearLayout r=row(); metric(r,a,av,ac); View sp=new View(this); r.addView(sp,new LinearLayout.LayoutParams(0,1,1)); metric(r,b,bv,bc); body.addView(r); gap(body,16);
    }
    private void metric(LinearLayout r,String title,String value,int color){
        LinearLayout c=column(); c.setBackground(bg(PANEL,0xFF25334B,15)); pad(c,13,12,13,12);
        c.addView(text(title,9,MUTED,true)); gap(c,5); c.addView(text(value,24,color,true));
        r.addView(c,new LinearLayout.LayoutParams(0,dp(82),1));
    }
    private void analytics(){
        heading("PRICE LAB  /  02","Анализ предмета","Введи цену из официального игрового рынка или своего источника.");
        LinearLayout form=column(); form.setBackground(bg(PANEL,0xFF25334B,18)); pad(form,16,16,16,16);
        form.addView(text("ПАРАМЕТРЫ СКИНА",11,CYAN,true)); gap(form,14);
        button(form,"РАСПОЗНАТЬ СКРИНШОТ РЫНКА / ГРАФИК",PURPLE,()->pickScreenshot());
        label(form,"НАЗВАНИЕ"); skinField=field(form,"Например, AKR «Tiger»",false); skinField.setText(formSkin);
        label(form,"ТЕКУЩАЯ ЦЕНА"); priceField=field(form,"Цена сейчас",true); priceField.setText(formPrice);
        label(form,"ЦЕНА ПОКУПКИ"); buyField=field(form,"Сколько заплатил",true); buyField.setText(formBuy);
        label(form,"КОЛИЧЕСТВО"); qtyField=field(form,"1",false); qtyField.setText(formQty.isEmpty()?"1":formQty);
        label(form,"ЦЕЛЕВАЯ ЦЕНА"); targetField=field(form,"Необязательно",true); targetField.setText(formTarget);
        label(form,"КОМИССИЯ ИГРЫ"); feeField=field(form,"Фиксировано: 20%",false); feeField.setText("20% — изменить нельзя"); feeField.setFocusable(false); feeField.setClickable(false); feeField.setLongClickable(false);
        if(screenshotPreviewUri!=null){
            label(form,"ЗАГРУЖЕННЫЙ СКРИНШОТ");
            ImageView preview=new ImageView(this); preview.setAdjustViewBounds(true);
            preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
            preview.setBackground(bg(PANEL2,0xFF2A3B56,12));
            try{preview.setImageURI(screenshotPreviewUri);}catch(Exception ignored){}
            form.addView(preview,lp(-1,210)); gap(form,12);
        }
        button(form,"РАССЧИТАТЬ АНАЛИЗ",CYAN,()->calculate());
        body.addView(form,lp(-1,-2)); gap(body,12);
        if(!lastSkin.isEmpty()) showAnalysisResult();
        TextView note=text("Прогноз не является гарантией. Без истории котировок приложение не рисует фиктивный график.",11,MUTED,false);
        body.addView(note);
    }
    private void captureAnalysisInputs(){
        if(skinField!=null)formSkin=skinField.getText().toString();
        if(priceField!=null)formPrice=priceField.getText().toString();
        if(buyField!=null)formBuy=buyField.getText().toString();
        if(qtyField!=null)formQty=qtyField.getText().toString();
        if(targetField!=null)formTarget=targetField.getText().toString();
        formFee="20";
    }

    private void calculate(){
        captureAnalysisInputs();
        String n=skinField.getText().toString().trim();
        double price=num(priceField), buy=num(buyField), fee=GAME_FEE_PERCENT;
        if(n.isEmpty()||n.length()>160){toast("Название должно содержать от 1 до 160 символов");return;}
        double qty=num(qtyField), target=num(targetField);
        if(!MarketMath.validInputs(price,buy,qty,target,fee)){toast("Проверь цену и количество");return;}
        lastSkin=n; lastPrice=price;
        double net=MarketMath.netPrice(price,fee);
        double pct=MarketMath.percentChange(net,buy);
        signalText=null;
        prefs.edit().putString("last_skin",n).putString("last_price",String.valueOf(price)).apply();
        addHistory(n,price);
        updateTrackedPrices(n,price);
        render();
        toast("Расчёт обновлён");
    }
    private void showAnalysisResult(){
        double price=lastPrice;
        double manualBuy=num(buyField);
        double buy=marketScreenshotMode?lastMarketBuyRequest:manualBuy;
        double qty=Math.max(1,num(qtyField));
        double fee=GAME_FEE_PERCENT;
        double net=MarketMath.netPrice(price,fee);
        double pnl=MarketMath.totalPnl(net,buy,qty);
        double pct=MarketMath.percentChange(net,buy);
        boolean hasOffers=lastMarketOfferCount>0 && Math.abs(price-lastMarketAverage)<0.005;
        boolean hasBid=marketScreenshotMode && lastMarketBuyRequest>0;
        double quickNet=hasOffers?MarketMath.netPrice(lastMarketLowest,fee):0;
        double quickPnl=buy>0?quickNet-buy:0;
        double margin=hasBid?net-lastMarketBuyRequest:0;
        double marginPct=hasBid?margin/lastMarketBuyRequest*100.0:0;
        double safeBid=hasOffers?net*0.85:0;

        LinearLayout result=column();
        result.setBackground(bg(0xFF101D2D,0xFF28506A,20));
        pad(result,18,18,18,18);
        result.addView(text("РЕШЕНИЕ ПО РЫНКУ",12,CYAN,true)); gap(result,6);
        result.addView(text(lastSkin,20,WHITE,true)); gap(result,14);

        LinearLayout average=column();
        average.setBackground(bg(0xFF17283A,0xFF315D78,16));
        pad(average,16,13,16,13);
        average.addView(text("СРЕДНЯЯ ЦЕНА · "+(hasOffers?lastMarketOfferCount+" предложения":"введённая цена"),11,MUTED,true));
        gap(average,5); average.addView(text(fmt(price)+" G",29,WHITE,true)); gap(average,3);
        average.addView(text("После комиссии "+fmt(fee)+"%: "+fmt(net)+" G",14,CYAN,true));
        result.addView(average,lp(-1,-2)); gap(result,10);

        if(marketScreenshotMode){
            if(hasBid){
                LinearLayout decision=column();
                so2.app.MarketIntelligence.Result decisionSample=so2.app.MarketIntelligence.analyze(lastMarketOffers);
                so2.app.PriceForecast.Result decisionForecast=forecastFor(lastSkin);
                so2.app.PriceHistoryHealth.Result decisionHistory=historyHealthFor(lastSkin);
                so2.app.RecommendationEngine.Result recommendation=so2.app.RecommendationEngine.evaluate(marginPct,decisionSample,decisionForecast,price,decisionHistory);
                int decisionColor=recommendation.level>=2?GREEN:(recommendation.level==1?0xFFFFC46B:RED);
                int decisionBg=recommendation.level>=2?0xFF12352F:(recommendation.level==1?0xFF3A3020:0xFF3A202A);
                decision.setBackground(bg(decisionBg,decisionColor,16));
                pad(decision,16,14,16,14);
                decision.addView(text(recommendation.verdict,19,decisionColor,true)); gap(decision,5);
                decision.addView(text(recommendation.reason,11,WHITE,false)); gap(decision,8);
                decision.addView(text("Текущий запрос на покупку: "+fmt(lastMarketBuyRequest)+" G",14,WHITE,true)); gap(decision,5);
                decision.addView(text("Ожидаемо после комиссии: "+fmt(net)+" G",14,WHITE,true)); gap(decision,5);
                decision.addView(text("Зазор: "+(margin>=0?"+":"")+fmt(margin)+" G ("+(marginPct>=0?"+":"")+fmtPct(marginPct)+")",16,decisionColor,true)); gap(decision,8);
                double targetEntry=MarketMath.maxBuyPriceForNetProfit(price,fee,10.0);
                decision.addView(text("Потолок покупки для +10% чистыми: "+fmt(targetEntry)+" G",13,CYAN,true)); gap(decision,4);
                decision.addView(text("Консервативный потолок с запасом 15%: "+fmt(safeBid)+" G",12,WHITE,true)); gap(decision,4);
                decision.addView(text("Ориентиры рассчитаны по текущей выборке, не гарантируют исполнение или будущую цену.",10,MUTED,false));
                result.addView(decision,lp(-1,-2)); gap(result,10);
            }else{
                result.addView(text("Не удалось найти верхний запрос на покупку на скриншоте. Без него нельзя честно посчитать зазор. Сделай скриншот, где видна строка «Запросов на покупку … от … G».",14,0xFFFFC46B,true)); gap(result,10);
            }
            if(hasOffers){
                so2.app.MarketIntelligence.Result marketCheck=so2.app.MarketIntelligence.analyze(lastMarketOffers);
                LinearLayout intelligence=column();
                int qualityColor=marketCheck.suspiciousCount>0||marketCheck.spreadPercent>25?0xFFFFC46B:GREEN;
                intelligence.setBackground(bg(0xFF17283A,0xFF315D78,15)); pad(intelligence,14,12,14,12);
                intelligence.addView(text("ПРОВЕРКА КАЧЕСТВА ВЫБОРКИ",10,CYAN,true)); gap(intelligence,5);
                intelligence.addView(text(so2.app.MarketIntelligence.qualityLabel(marketCheck),15,qualityColor,true)); gap(intelligence,4);
                intelligence.addView(text("Медиана: "+fmt(marketCheck.median)+" G · разброс: "+fmt(marketCheck.spreadPercent)+"% · выбросов: "+marketCheck.suspiciousCount,11,WHITE,true)); gap(intelligence,4);
                intelligence.addView(text(so2.app.MarketIntelligence.explanation(marketCheck),10,MUTED,false));
                result.addView(intelligence,lp(-1,-2)); gap(result,8);
                so2.app.PriceHistoryHealth.Result historyHealth=historyHealthFor(lastSkin);
                LinearLayout historyCard=column();
                int historyColor=historyHealth.stale||historyHealth.volatileMarket?0xFFFFC46B:GREEN;
                historyCard.setBackground(bg(PANEL,0xFF35445B,15)); pad(historyCard,14,12,14,12);
                historyCard.addView(text("КОНТРОЛЬ ИСТОРИИ ЦЕН",10,CYAN,true)); gap(historyCard,5);
                historyCard.addView(text(so2.app.PriceHistoryHealth.label(historyHealth),14,historyColor,true)); gap(historyCard,4);
                historyCard.addView(text("Наблюдений: "+historyHealth.observations+" · последнее обновление: "+(historyHealth.ageDays<0?"нет данных":historyHealth.ageDays+" дн. назад"),11,WHITE,true)); gap(historyCard,4);
                historyCard.addView(text(so2.app.PriceHistoryHealth.explanation(historyHealth),10,MUTED,false));
                result.addView(historyCard,lp(-1,-2)); gap(result,8);

                LinearLayout quick=column(); quick.setBackground(bg(PANEL,0xFF35445B,16)); pad(quick,15,12,15,12);
                quick.addView(text("ПРОВЕРКА ПО САМОЙ НИЗКОЙ ЦЕНЕ",11,MUTED,true)); gap(quick,4);
                quick.addView(text(fmt(lastMarketLowest)+" G → "+fmt(quickNet)+" G после комиссии",14,WHITE,true)); gap(quick,3);
                if(hasBid)quick.addView(text("Зазор к текущему запросу: "+(quickPnl>=0?"+":"")+fmt(quickPnl)+" G",13,quickPnl>=0?GREEN:RED,true));
                result.addView(quick,lp(-1,-2)); gap(result,8);
            }
            result.addView(text("Расчёт использует цену верхнего запроса как цену входа, а среднее четырёх дешёвых предложений — как ориентир выхода. Это оценка, не гарантия сделки.",11,MUTED,false)); gap(result,12);
        }else if(buy>0){
            LinearLayout profit=column(); profit.setBackground(bg(pnl>=0?0xFF12352F:0xFF3A202A,pnl>=0?0xFF2C8C70:0xFF9B4657,16)); pad(profit,16,13,16,13);
            profit.addView(text("ТВОЙ РЕЗУЛЬТАТ",11,MUTED,true)); gap(profit,4);
            profit.addView(text((pnl>=0?"+":"")+fmt(pnl)+" G",27,pnl>=0?GREEN:RED,true)); gap(profit,3);
            profit.addView(text("Покупка за "+fmt(buy)+" G · "+fmt(qty)+" шт. · "+(pct>=0?"+":"")+fmtPct(pct),13,WHITE,true));
            result.addView(profit,lp(-1,-2)); gap(result,10);
        }else{
            result.addView(text("Укажи цену покупки — покажу ожидаемую прибыль.",13,MUTED,false)); gap(result,10);
        }
        if(buy>0){
            double breakEven=MarketMath.breakEvenSellPrice(buy,fee);
            result.addView(text("ТОЧКА БЕЗУБЫТОЧНОСТИ: "+fmt(breakEven)+" G",13,CYAN,true)); gap(result,4);
            result.addView(text("Продажа ниже этой цены после комиссии 20% даст убыток; выше — положительный результат до прочих возможных расходов.",10,MUTED,false)); gap(result,10);
        }
        button(result,"ДОБАВИТЬ В ИЗБРАННОЕ",PURPLE,()->saveWatch(lastSkin,lastPrice));
        button(result,"ДОБАВИТЬ В ПОРТФЕЛЬ",CYAN,()->savePortfolio(lastSkin,lastPrice,buy,qty,num(targetField)));
        body.addView(result,lp(-1,-2)); gap(body,12);

        /* Raw graph screenshots are not shown in the market-decision flow. */
        if(false && lastOcrPrices!=null && lastOcrPrices.length>1){
            LinearLayout ocr=column(); ocr.setBackground(bg(PANEL,0xFF25334B,18)); pad(ocr,15,14,15,14);
            ocr.addView(text("РАСПОЗНАННЫЙ ГРАФИК",10,CYAN,true)); gap(ocr,8);
            ChartView cv=new ChartView(this); cv.set(lastOcrPrices,CYAN); ocr.addView(cv,lp(-1,150));
            ocr.addView(text(Verdict.of(lastOcrPrices).why,11,MUTED,false)); body.addView(ocr,lp(-1,-2)); gap(body,12);
        }
        addForecastCard(result,lastSkin);
    }

    private so2.app.PriceHistoryHealth.Result historyHealthFor(String name){
        JSONArray history=readHistory(name);
        long[] times=new long[history.length()];
        double[] prices=new double[history.length()];
        for(int i=0;i<history.length();i++){
            JSONObject point=history.optJSONObject(i);
            if(point==null)continue;
            times[i]=point.optLong("t",0);
            prices[i]=point.optDouble("p",Double.NaN);
        }
        return so2.app.PriceHistoryHealth.analyze(times,prices,System.currentTimeMillis(),prefs.getInt("stale_days",7));
    }

    private so2.app.PriceForecast.Result forecastFor(String name){
        JSONArray history=readHistory(name);
        long[] times=new long[history.length()];
        double[] prices=new double[history.length()];
        for(int i=0;i<history.length();i++){
            JSONObject point=history.optJSONObject(i);
            if(point==null)continue;
            times[i]=point.optLong("t",0);
            prices[i]=point.optDouble("p",Double.NaN);
        }
        return so2.app.PriceForecast.calculate(times,prices);
    }

    private void addForecastCard(LinearLayout parent,String name){
        JSONArray history=readHistory(name);
        long[] times=new long[history.length()];
        double[] prices=new double[history.length()];
        for(int i=0;i<history.length();i++){
            JSONObject point=history.optJSONObject(i);
            if(point==null)continue;
            times[i]=point.optLong("t",0);
            prices[i]=point.optDouble("p",Double.NaN);
        }
        so2.app.PriceForecast.Result forecast=so2.app.PriceForecast.calculate(times,prices);
        LinearLayout card=column();
        card.setBackground(bg(PANEL,0xFF315D78,18));
        pad(card,15,14,15,14);
        card.addView(text("ПЕРСПЕКТИВА ЦЕНЫ",11,CYAN,true)); gap(card,6);
        if(!forecast.available){
            card.addView(text("Пока недостаточно истории для прогноза. Нужны минимум 5 замеров цены за период не менее суток. Каждый новый скриншот будет добавлять точку наблюдения.",13,MUTED,false));
        }else{
            card.addView(text("Оценка по устойчивому экспоненциальному тренду с затуханием и диапазоном неопределённости. Это не гарантия будущей цены.",11,MUTED,false)); gap(card,8);
            String[] labels={"Через 1 день","Через 3 дня","Через 7 дней"};
            double[] values={forecast.day1,forecast.day3,forecast.day7};
            double[] lows={forecast.low1,forecast.low3,forecast.low7};
            double[] highs={forecast.high1,forecast.high3,forecast.high7};
            for(int i=0;i<labels.length;i++){
                LinearLayout line=row();
                LinearLayout left=column(); left.addView(text(labels[i],12,WHITE,true));
                left.addView(text(fmt(lows[i])+"–"+fmt(highs[i])+" G · диапазон",10,MUTED,false));
                line.addView(left,new LinearLayout.LayoutParams(0,-2,1));
                line.addView(text(fmt(values[i])+" G",16,CYAN,true));
                card.addView(line,lp(-1,-2)); gap(card,7);
            }
            card.addView(text("Точность прогноза зависит от количества и регулярности прошлых замеров. При резком изменении рынка диапазон может не покрыть фактическую цену.",10,MUTED,false));
        }
        parent.addView(card,lp(-1,-2));
    }
    private void portfolio(){
        heading("MY ASSETS  /  03","Портфель","Локальный учёт покупок и оценка по последней введённой цене.");
        JSONArray a=readArray("portfolio"); double total=0,cost=0;
        for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null){double q=o.optDouble("qty",0);total+=q*o.optDouble("price",0);cost+=q*o.optDouble("buy",0);}}
        double netTotal=total*(1.0-GAME_FEE_PERCENT/100.0);
        rowMetric("РЫНОЧНАЯ ОЦЕНКА",""+fmt(total),CYAN,"ВЛОЖЕНО",""+fmt(cost),PURPLE);
        double totalPnl=netTotal-cost;
        body.addView(text("ЧИСТАЯ ВЫРУЧКА ПОСЛЕ 20%: "+fmt(netTotal)+" G",13,CYAN,true)); gap(body,5);
        body.addView(text("ОБЩИЙ P/L ПОСЛЕ КОМИССИИ: "+(totalPnl>=0?"+":"")+fmt(totalPnl)+" G",16,totalPnl>=0?GREEN:RED,true)); gap(body,6);
        body.addView(text("Оценка по сохранённым ценам. Фактическая цена продажи может отличаться.",11,MUTED,false)); gap(body,14);
        button(body,"ЭКСПОРТ ПОРТФЕЛЯ В CSV",PURPLE,()->exportPortfolioCsv());
        button(body,"СОЗДАТЬ РЕЗЕРВНУЮ КОПИЮ",CYAN,()->exportBackup());
        button(body,"ВОССТАНОВИТЬ ИЗ КОПИИ",PURPLE,()->importBackup());
        if(a.length()==0) empty("Портфель пока пуст","Открой Анализ и добавь предмет после заполнения цены и количества.");
        for(int i=a.length()-1;i>=0;i--){JSONObject o=a.optJSONObject(i);if(o!=null)itemCard(o,true);}
    }
    private void watchlist(){
        heading("TRACKER  /  04","Избранное","Наблюдай за предметами и обновляй цены вручную.");
        JSONArray a=readArray("watchlist");
        if(a.length()==0) empty("Нет отслеживаемых скинов","Добавь предмет на экране Анализ.");
        for(int i=a.length()-1;i>=0;i--){JSONObject o=a.optJSONObject(i);if(o!=null)itemCard(o,false);}
    }
    private void itemCard(JSONObject o,boolean portfolioMode){
        LinearLayout c=column(); c.setBackground(bg(PANEL,0xFF25334B,16)); pad(c,14,13,14,13);
        String name=o.optString("name","Skin"); double price=o.optDouble("price",0);
        c.addView(text(name,15,WHITE,true)); gap(c,6);
        c.addView(text("Цена: "+(price>0?fmt(price):"не указана")+(portfolioMode?"   •   Кол-во: "+o.optDouble("qty",1):""),12,MUTED,false));
        if(portfolioMode){
            double buy=o.optDouble("buy",0),qty=o.optDouble("qty",1),target=o.optDouble("target",0);
            double grossPnl=(price-buy)*qty;
            double netPnl=(price*(1.0-GAME_FEE_PERCENT/100.0)-buy)*qty;
            gap(c,5);
            if(price>0&&buy>0&&qty>0){
                c.addView(text("P/L ПОСЛЕ 20%: "+(netPnl>=0?"+":"")+fmt(netPnl)+" G  ("+fmtPct(netPnl/(buy*qty)*100)+")",12,netPnl>=0?GREEN:RED,true)); gap(c,3);
                c.addView(text("До комиссии: "+(grossPnl>=0?"+":"")+fmt(grossPnl)+" G",10,MUTED,false));
            }else c.addView(text("P/L: недостаточно данных для расчёта",11,MUTED,false));
            if(target>0){gap(c,4);c.addView(text("Цель: "+fmt(target)+(price>=target?"  •  ЦЕЛЬ ДОСТИГНУТА":"  •  до цели "+fmt(target-price)),11,price>=target?GREEN:MUTED,false));}
        }
        gap(c,10);
        LinearLayout actions=row();
        TextView update=text("ОБНОВИТЬ ЦЕНУ",10,CYAN,true); actions.addView(update);
        View sp=new View(this); actions.addView(sp,new LinearLayout.LayoutParams(0,1,1));
        TextView del=text("УДАЛИТЬ",10,RED,true); actions.addView(del);
        c.addView(actions); update.setOnClickListener(v->{formSkin=name;formPrice=price>0?fmt(price):"";formBuy=portfolioMode?String.valueOf(o.optDouble("buy",0)):"";formQty=portfolioMode?String.valueOf(o.optDouble("qty",1)):"1";formTarget=portfolioMode?String.valueOf(o.optDouble("target",0)):"";formFee="20";lastSkin="";lastPrice=0;lastOcrPrices=null;lastMarketAverage=0;lastMarketLowest=0;lastMarketBuyRequest=0;lastMarketOfferCount=0;lastMarketOffers=null;marketScreenshotMode=false;tab=1;render();});
        del.setOnClickListener(v->{removeItem(portfolioMode?"portfolio":"watchlist",name);render();});
        body.addView(c,lp(-1,-2)); gap(body,10);
    }
    private void empty(String title,String sub){
        LinearLayout c=column(); c.setGravity(Gravity.CENTER); c.setBackground(bg(PANEL,0xFF25334B,18)); pad(c,18,25,18,25);
        c.addView(text("◇",30,PURPLE,true)); TextView t=text(title,16,WHITE,true); t.setGravity(Gravity.CENTER); c.addView(t); gap(c,6);
        TextView s=text(sub,11,MUTED,false); s.setGravity(Gravity.CENTER); c.addView(s);
        body.addView(c,lp(-1,-2)); gap(body,12);
    }
    private void updateTrackedPrices(String name,double price){
        for(String key:new String[]{"watchlist","portfolio"}){
            JSONArray a=readArray(key); boolean changed=false;
            for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null&&name.equals(o.optString("name"))){try{o.put("price",price);o.put("updated",System.currentTimeMillis());changed=true;}catch(Exception ignored){}}}
            if(changed)saveArray(key,a);
        }
    }
    private void saveWatch(String name,double price){
        try{JSONArray a=readArray("watchlist"); removeFrom(a,name); JSONObject o=new JSONObject();o.put("name",name);o.put("price",price);o.put("updated",System.currentTimeMillis());a.put(o);saveArray("watchlist",a);toast("Добавлено в избранное");}
        catch(Exception e){toast("Не удалось сохранить");}
    }
    private void savePortfolio(String name,double price,double buy,double qty,double target){
        if(buy<=0||qty<=0){toast("Для портфеля укажи цену покупки и количество");return;}
        try{JSONArray a=readArray("portfolio");removeFrom(a,name);JSONObject o=new JSONObject();o.put("name",name);o.put("price",price);o.put("buy",buy);o.put("qty",qty);o.put("target",target);o.put("updated",System.currentTimeMillis());a.put(o);saveArray("portfolio",a);toast("Добавлено в портфель");}
        catch(Exception e){toast("Не удалось сохранить");}
    }
    private void removeItem(String key,String name){JSONArray a=readArray(key);removeFrom(a,name);saveArray(key,a);toast("Удалено");}
    private void removeFrom(JSONArray a,String name){for(int i=a.length()-1;i>=0;i--){JSONObject o=a.optJSONObject(i);if(o!=null&&name.equals(o.optString("name")))a.remove(i);}}
    private JSONArray readArray(String key){try{return new JSONArray(prefs.getString(key,"[]"));}catch(Exception e){return new JSONArray();}}
    private void saveArray(String key,JSONArray a){
        if(!"portfolio".equals(key)&&!"watchlist".equals(key)){toast("Недопустимый раздел данных");return;}
        try{
            validateBackupItems(a,"portfolio".equals(key));
            String encoded=a.toString();
            if(encoded.length()>2*1024*1024)throw new IllegalArgumentException("Список слишком большой");
            if(!prefs.edit().putString(key,encoded).commit())throw new IllegalStateException("Запись не подтверждена");
        }catch(Exception e){toast("Не удалось сохранить: "+e.getMessage());}
    }
    private void addHistory(String name,double price){
        try{
            JSONArray h=readHistory(name);
            long now=System.currentTimeMillis();
            if(h.length()>0){
                JSONObject last=h.optJSONObject(h.length()-1);
                if(last!=null){
                    double previous=last.optDouble("p",Double.NaN);
                    long previousTime=last.optLong("t",0);
                    boolean samePrice=finite(previous)&&Math.abs(previous-price)<0.0000001;
                    // Keep unchanged-price observations at most once per six hours.
                    // This lets a genuinely flat market build a usable history without
                    // flooding storage every time the user recalculates.
                    if(samePrice && previousTime>0 && now-previousTime<6L*60L*60L*1000L)return;
                }
            }
            JSONObject o=new JSONObject();o.put("t",now);o.put("p",price);h.put(o);
            while(h.length()>200)h.remove(0);
            prefs.edit().putString("history_"+name,h.toString()).apply();
        }catch(Exception ignored){}
    }
    private JSONArray readHistory(String name){try{return new JSONArray(prefs.getString("history_"+name,"[]"));}catch(Exception e){return new JSONArray();}}
    private boolean finite(double value){return !Double.isNaN(value)&&!Double.isInfinite(value);}
    private double num(EditText e){if(e==null)return 0;try{return Double.parseDouble(e.getText().toString().trim().replace(',','.'));}catch(Exception ex){return 0;}}
    private double num(String value){if(value==null)return 20;try{return Double.parseDouble(value.trim().replace(',','.'));}catch(Exception ex){return 20;}}
    private String fmt(double v){return String.format(Locale.US,"%.2f",v);}
    private String fmtPct(double v){return String.format(Locale.US,"%+.1f%%",v);}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}

    private void exportPortfolioCsv(){
        JSONArray a=readArray("portfolio");
        StringBuilder csv=new StringBuilder("name,current_price,buy_price,quantity,target_price,updated\n");
        for(int i=0;i<a.length();i++){
            JSONObject o=a.optJSONObject(i);if(o==null)continue;
            csv.append(csvCell(o.optString("name",""))).append(',')
                .append(o.optDouble("price",0)).append(',')
                .append(o.optDouble("buy",0)).append(',')
                .append(o.optDouble("qty",1)).append(',')
                .append(o.optDouble("target",0)).append(',')
                .append(o.optLong("updated",0)).append('\n');
        }
        Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE,"so2-analiz-portfolio.csv");
        try{
            pendingExport=csv.toString();
            startActivityForResult(intent,EXPORT_PORTFOLIO);
        }catch(Exception e){pendingExport=null;toast("Не удалось открыть сохранение файла");}
    }
    private String pendingBackup;
    private void exportBackup(){
        requestBackupPassword("Зашифровать резервную копию", password -> exportBackupWithPassword(password));
    }
    private void exportBackupWithPassword(char[] password){
        try{
            JSONObject root=new JSONObject(); root.put("format","so2-analiz-backup"); root.put("version",1);
            root.put("created",System.currentTimeMillis());
            JSONObject data=new JSONObject();
            java.util.Map<String,?> all=prefs.getAll();
            for(String key:all.keySet()){
                Object value=all.get(key);
                if(!allowedBackupKey(key))continue;
                if(value instanceof String || value instanceof Boolean || value instanceof Integer || value instanceof Long || value instanceof Float)
                    data.put(key,value);
            }
            root.put("data",data);
            byte[] plain=root.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            if(plain.length>5*1024*1024)throw new IllegalArgumentException("Резервная копия слишком большая");
            byte[] encrypted=BackupCrypto.encrypt(plain,password);
            JSONObject envelope=new JSONObject(); envelope.put("format","so2-analiz-encrypted-backup");
            envelope.put("version",1); envelope.put("cipher","AES-256-GCM");
            envelope.put("payload",BackupCrypto.toHex(encrypted));
            Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json"); i.putExtra(Intent.EXTRA_TITLE,"so2-analiz-encrypted-backup.json");
            pendingBackup=envelope.toString(2); startActivityForResult(i,EXPORT_BACKUP);
        }catch(Exception e){pendingBackup=null;toast("Не удалось зашифровать копию: "+e.getMessage());}
        finally{java.util.Arrays.fill(password,'\0');}
    }
    private interface PasswordCallback { void accept(char[] password); }
    private void requestBackupPassword(String title,PasswordCallback callback){
        EditText field=new EditText(this);
        field.setSingleLine(true); field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        field.setHint("Не менее 10 символов");
        LinearLayout box=column();pad(box,18,8,18,4);
        box.addView(text("Пароль не сохраняется в приложении. Запомни его: без него копию нельзя будет открыть.",12,MUTED,false));
        gap(box,10);box.addView(field,lp(-1,52));
        new AlertDialog.Builder(this).setTitle(title).setView(box)
            .setNegativeButton("Отмена",null).setPositiveButton("Продолжить",(d,w)->{
                String value=field.getText().toString();
                if(value.length()<10){toast("Пароль должен содержать минимум 10 символов");return;}
                callback.accept(value.toCharArray());
            }).show();
    }
    private void importBackup(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        try{startActivityForResult(i,IMPORT_BACKUP);}catch(Exception e){toast("Не удалось открыть выбор файла");}
    }
    private void restoreBackup(Uri uri){
        try(InputStream in=getContentResolver().openInputStream(uri)){
            if(in==null)throw new IllegalStateException("Файл недоступен");
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
            byte[] buf=new byte[8192]; int n; while((n=in.read(buf))!=-1){if(bytes.size()+n>12*1024*1024)throw new IllegalArgumentException("Файл слишком большой");bytes.write(buf,0,n);}
            String raw=new String(bytes.toByteArray(),java.nio.charset.StandardCharsets.UTF_8);
            JSONObject envelope=new JSONObject(raw);
            if("so2-analiz-encrypted-backup".equals(envelope.optString("format"))){
                if(envelope.optInt("version")!=1||!"AES-256-GCM".equals(envelope.optString("cipher")))throw new IllegalArgumentException("Неподдерживаемое шифрование");
                String payload=envelope.optString("payload","");
                requestBackupPassword("Расшифровать резервную копию",password->{
                    try{
                        byte[] plain=BackupCrypto.decrypt(BackupCrypto.fromHex(payload),password);
                        if(plain.length>5*1024*1024)throw new IllegalArgumentException("Расшифрованный файл слишком большой");
                        restoreBackupJson(new String(plain,java.nio.charset.StandardCharsets.UTF_8));
                    }catch(Exception e){toast("Не удалось расшифровать: неверный пароль или повреждённый файл");}
                    finally{java.util.Arrays.fill(password,'\0');}
                });
            }else restoreBackupJson(raw);
        }catch(Exception e){toast("Не удалось открыть копию: "+e.getMessage());}
    }
    private void restoreBackupJson(String raw){
        try{
            JSONObject root=new JSONObject(raw);
            if(!"so2-analiz-backup".equals(root.optString("format")) || root.optInt("version")!=1)throw new IllegalArgumentException("Неподдерживаемый формат копии");
            JSONObject data=root.optJSONObject("data"); if(data==null)throw new IllegalArgumentException("В копии нет данных");
            JSONArray portfolio=new JSONArray(data.optString("portfolio","[]"));
            JSONArray watchlist=new JSONArray(data.optString("watchlist","[]"));
            validateBackupItems(portfolio,true); validateBackupItems(watchlist,false);
            java.util.Iterator<String> checkKeys=data.keys();
            while(checkKeys.hasNext()){
                String key=checkKeys.next(); Object value=data.opt(key);
                if(!allowedBackupKey(key))throw new IllegalArgumentException("Неизвестный ключ копии: "+key);
                if(!(value instanceof String || value instanceof Boolean || value instanceof Integer || value instanceof Long || value instanceof Double || value instanceof Float))
                    throw new IllegalArgumentException("Некорректное поле: "+key);
                if(value instanceof String && ((String)value).length()>1000000)
                    throw new IllegalArgumentException("Слишком длинное поле: "+key);
            }
            SharedPreferences.Editor edit=prefs.edit();
            edit.remove("portfolio").remove("watchlist");
            java.util.Iterator<String> keys=data.keys();
            while(keys.hasNext()){
                String key=keys.next(); Object value=data.opt(key);
                if(value instanceof String)edit.putString(key,(String)value);
                else if(value instanceof Boolean)edit.putBoolean(key,(Boolean)value);
                else if(value instanceof Integer)edit.putInt(key,(Integer)value);
                else if(value instanceof Long)edit.putLong(key,(Long)value);
                else if(value instanceof Double)edit.putFloat(key,((Double)value).floatValue());
            }
            if(!edit.commit())throw new IllegalStateException("Не удалось записать данные");
            restoreSession(); render();
            toast("Копия восстановлена: "+portfolio.length()+" активов, "+watchlist.length()+" избранных");
        }catch(Exception e){toast("Не удалось восстановить: "+e.getMessage());}
    }
    private boolean allowedBackupKey(String key){
        return key.equals("portfolio")||key.equals("watchlist")||
            key.equals("form_skin")||key.equals("form_price")||key.equals("form_buy")||
            key.equals("form_qty")||key.equals("form_target")||key.equals("form_fee")||
            key.equals("last_skin")||key.equals("last_price")||
            key.equals("stale_days")||key.equals("near_target_percent")||
            key.startsWith("history_") && key.length()>8 && key.length()<=160;
    }
    private void validateBackupItems(JSONArray items,boolean portfolioMode){
        if(items.length()>1000)throw new IllegalArgumentException("Слишком много записей");
        for(int i=0;i<items.length();i++){
            JSONObject o=items.optJSONObject(i);
            if(o==null || o.optString("name","").trim().isEmpty() || o.optString("name","").length()>160)throw new IllegalArgumentException("Некорректная запись №"+(i+1));
            double price=o.optDouble("price",0), buy=o.optDouble("buy",0), qty=o.optDouble("qty",1), target=o.optDouble("target",0);
            if(!finite(price)||!finite(buy)||!finite(qty)||!finite(target)||price<0||buy<0||qty<=0||target<0)
                throw new IllegalArgumentException("Некорректные числа в записи №"+(i+1));
            if(portfolioMode && buy<=0)throw new IllegalArgumentException("У позиции нет цены покупки");
            if(o.has("updated") && o.optLong("updated",-1)<0)throw new IllegalArgumentException("Некорректная дата в записи №"+(i+1));
        }
    }
    private String pendingExport;
    private String csvCell(String value){
        if(value==null)return "";
        return '"' + value.replace("\"", "\"\"") + '"';
    }
    private void resetAnalysisForNewScreenshot(){
        formSkin=""; formPrice=""; formBuy=""; formQty="1"; formTarget=""; formFee="20";
        lastSkin=""; lastPrice=0; lastOcrPrices=null; lastMarketAverage=0; lastMarketLowest=0; lastMarketOfferCount=0; lastMarketOffers=null; screenshotPreviewUri=null;
        if(prefs!=null)prefs.edit().putString("form_skin","").putString("form_price","")
            .putString("form_buy","").putString("form_qty","1").putString("form_target","")
            .putString("form_fee","20").remove("last_skin").putString("last_price","0").apply();
        if(skinField!=null)skinField.setText("");
        if(priceField!=null)priceField.setText("");
        if(buyField!=null)buyField.setText("");
        if(qtyField!=null)qtyField.setText("1");
        if(targetField!=null)targetField.setText("");
        if(feeField!=null)feeField.setText("20");
    }
    private void pickScreenshot(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("image/*");
        try{startActivityForResult(i,PICK_SCREENSHOT);}catch(Exception e){toast("Не удалось открыть галерею");}
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==EXPORT_BACKUP){
            if(resultCode==RESULT_OK&&data!=null&&data.getData()!=null&&pendingBackup!=null){
                try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new IllegalStateException("Файл недоступен");out.write(pendingBackup.getBytes(java.nio.charset.StandardCharsets.UTF_8));toast("Резервная копия сохранена");}
                catch(Exception e){toast("Ошибка сохранения копии: "+e.getMessage());}
            }
            pendingBackup=null; return;
        }
        if(requestCode==IMPORT_BACKUP){
            if(resultCode==RESULT_OK&&data!=null&&data.getData()!=null){
                new AlertDialog.Builder(this).setTitle("Восстановить данные?").setMessage("Текущие локальные данные будут заменены содержимым выбранной копии.")
                    .setNegativeButton("Отмена",null).setPositiveButton("Восстановить",(d,w)->restoreBackup(data.getData())).show();
            }
            return;
        }
        if(requestCode==EXPORT_PORTFOLIO){
            if(resultCode==RESULT_OK&&data!=null&&data.getData()!=null&&pendingExport!=null){
                try(OutputStream out=getContentResolver().openOutputStream(data.getData())){
                    if(out==null)throw new IllegalStateException("Файл недоступен");
                    out.write(pendingExport.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    toast("CSV-файл сохранён");
                }catch(Exception e){toast("Ошибка экспорта: "+e.getMessage());}
            }
            pendingExport=null;
            return;
        }
        if(requestCode!=PICK_SCREENSHOT||resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        resetAnalysisForNewScreenshot();
        screenshotPreviewUri=uri;
        try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
        tab=1; render();
        toast("Скриншот загружен — распознаю текст");
        try{
            InputStream in=getContentResolver().openInputStream(uri);
            Bitmap src; try{src=BitmapFactory.decodeStream(in);}finally{if(in!=null)in.close();}
            if(src==null)throw new IllegalArgumentException("Изображение не читается");
            final Bitmap bitmap=src;
            TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(InputImage.fromBitmap(bitmap,0))
                .addOnSuccessListener(this, result -> {
                    try {
                        double[] graph = null;
                        try {
                            final float sx = bitmap.getWidth() / 2340f;
                            final float sy = bitmap.getHeight() / 1080f;
                            graph = so2.app.Chart.auto((x,y) -> bitmap.getPixel(
                                Math.max(0, Math.min(bitmap.getWidth()-1, (int)(x*sx))),
                                Math.max(0, Math.min(bitmap.getHeight()-1, (int)(y*sy)))));
                        } catch (Exception ignored) { graph = null; }
                        handleMarketScreenshot(result,bitmap,graph);
                    } finally { bitmap.recycle(); recognizer.close(); }
                })
                .addOnFailureListener(this, error -> {
                    bitmap.recycle(); recognizer.close();
                    toast("Не удалось распознать текст: "+error.getMessage());
                });
        }catch(Exception e){toast("Ошибка чтения скриншота: "+(e.getMessage()==null?"неподдерживаемый файл":e.getMessage()));}
    }

    private void handleMarketScreenshot(Text result,Bitmap bitmap,double[] graph){
        java.util.ArrayList<String> candidates=new java.util.ArrayList<>();
        java.util.ArrayList<String> prices=new java.util.ArrayList<>();
        java.util.ArrayList<String> buyRequests=new java.util.ArrayList<>();
        for(Text.TextBlock block:result.getTextBlocks()){
            for(Text.Line line:block.getLines()){
                String value=line.getText().trim();
                if(value.isEmpty())continue;
                android.graphics.Rect bounds=line.getBoundingBox();
                float left=bounds==null?0f:bounds.left/(float)bitmap.getWidth();
                float top=bounds==null?0f:bounds.top/(float)bitmap.getHeight();
                float right=bounds==null?1f:bounds.right/(float)bitmap.getWidth();
                float bottom=bounds==null?1f:bounds.bottom/(float)bitmap.getHeight();
                if(so2.app.MarketScreenshotParser.isSellerOfferPrice(value,left,top,right,bottom))
                    prices.add(value);
                else if(so2.app.MarketScreenshotParser.isBuyRequestPrice(value,left,top,right,bottom))
                    buyRequests.add(value);
                String lower=value.toLowerCase(Locale.ROOT);
                boolean itemNameZone=(top<0.12f && left<0.42f) ||
                    (left<0.34f && top>0.34f && top<0.52f);
                if(itemNameZone && value.length()>=3 && value.length()<=80 &&
                   !value.matches(".*\\d{3,}.*") &&
                   !lower.matches(".*(market|search|request|price|цена|поиск|запрос|лот|купить|продать|назад|название|standoff|stand off|скины|фильтр|сортировка|запросов).*"))
                    candidates.add(value);
            }
        }
        java.util.Collections.sort(prices,(a,b)->{
            Double pa=so2.app.MarketScreenshotParser.parsePrice(a);
            Double pb=so2.app.MarketScreenshotParser.parsePrice(b);
            if(pa==null)return 1;if(pb==null)return -1;return Double.compare(pa,pb);
        });
        lastOcrPrices = graph!=null && graph.length>1 ? graph : null;
        if(candidates.isEmpty() && prices.isEmpty() && lastOcrPrices==null){
            toast("Не удалось распознать данные. Попробуй более чёткий скриншот."); return;
        }
        tab=1; render();
        final String[] choices=candidates.toArray(new String[0]);
        Runnable applyPrice=()->chooseRecognizedPrice(prices,buyRequests);
        Runnable applyFirst=()->{
            if(candidates.size()==1 && skinField!=null)skinField.setText(candidates.get(0));
            applyPrice.run();
            toast("Распознавание завершено — проверь название и цену");
        };
        if(choices.length>1){
            new AlertDialog.Builder(this).setTitle("Выбери название скина")
                .setItems(choices,(dialog,which)->{
                    if(skinField!=null)skinField.setText(choices[which]);
                    applyPrice.run();
                    toast("Название выбрано — проверь цену");
                }).setNegativeButton("Пропустить",(d,w)->applyFirst.run()).show();
        }else applyFirst.run();
        boolean hasBuyRequest=buyRequests!=null&&!buyRequests.isEmpty();
        String coverage=so2.app.MarketScreenshotParser.dataCoverage(prices.size(),hasBuyRequest);
        String coverageNote=so2.app.MarketScreenshotParser.dataCoverageNote(prices.size(),hasBuyRequest);
        TextView summary=text("OCR: "+candidates.size()+" вариантов названия, "+prices.size()
            +" цен продавцов, "+(hasBuyRequest?"запрос покупателя найден":"запрос покупателя не найден")+". "
            +(lastOcrPrices!=null?"График распознан. ":"")+"ОБЪЁМ ДАННЫХ: "+coverage
            +"\n"+coverageNote+"\nПроверь поля перед расчётом.",11,
            prices.size()>=4&&hasBuyRequest?GREEN:0xFFFFC46B,false);
        body.addView(summary);
    }

    private void chooseRecognizedPrice(java.util.ArrayList<String> lines,java.util.ArrayList<String> buyRequests){
        marketScreenshotMode=true;
        lastMarketBuyRequest=0;
        if(buyRequests!=null){
            for(String line:buyRequests){Double bid=so2.app.MarketScreenshotParser.parsePrice(line);if(bid!=null)lastMarketBuyRequest=Math.max(lastMarketBuyRequest,bid);}
        }
        if(lines==null||lines.isEmpty())return;
        java.util.ArrayList<Double> values=new java.util.ArrayList<>();
        for(String line:lines){
            Double value=so2.app.MarketScreenshotParser.parsePrice(line);
            if(value!=null && value>0)values.add(value);
        }
        if(values.isEmpty())return;
        java.util.Collections.sort(values);
        int count=Math.min(4,values.size());
        double[] offerValues=new double[values.size()];
        for(int i=0;i<values.size();i++)offerValues[i]=values.get(i);
        lastMarketOffers=offerValues;
        lastMarketAverage=so2.app.MarketScreenshotParser.averageLowestFour(offerValues);
        lastMarketLowest=values.get(0);
        lastMarketOfferCount=values.size();
        if(priceField!=null)priceField.setText(fmt(lastMarketAverage));
        toast("Среднее по "+count+" самым дешёвым предложениям: "+fmt(lastMarketAverage));
    }

    private Double firstPrice(java.util.ArrayList<String> lines){
        // First prefer decimal prices; only accept integer values when line has an explicit price cue.
        for(String line:lines){
            Double value=so2.app.MarketScreenshotParser.parsePrice(line);
            if(value!=null)return value;
        }
        return null;
    }

    private class Chart extends View{
        Paint p=new Paint(3); JSONArray data;
        Chart(Context c,JSONArray d){super(c);data=d;}
        protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();p.setColor(0xFF25334B);p.setStrokeWidth(1);
            for(int i=1;i<4;i++)c.drawLine(0,h*i/4,w,h*i/4,p);
            int n=data.length();if(n<2)return;double min=Double.MAX_VALUE,max=-Double.MAX_VALUE;
            for(int i=0;i<n;i++){double v=data.optJSONObject(i).optDouble("p");min=Math.min(min,v);max=Math.max(max,v);}
            if(max<=min){max=min+1;}Path path=new Path();
            boolean hasPoint=false;for(int i=0;i<n;i++){JSONObject point=data.optJSONObject(i);if(point==null)continue;double value=point.optDouble("p",Double.NaN);if(!finite(value))continue;float x=w*i/(n-1),y=(float)(h-8-(value-min)/(max-min)*(h-16));if(!hasPoint){path.moveTo(x,y);hasPoint=true;}else path.lineTo(x,y);}
            p.setColor(CYAN);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));c.drawPath(path,p);p.setStyle(Paint.Style.FILL);
            JSONObject last=null;for(int i=n-1;i>=0&&last==null;i--)last=data.optJSONObject(i);if(last!=null){p.setColor(PURPLE);float y=(float)(h-8-(last.optDouble("p")-min)/(max-min)*(h-16));c.drawCircle(w-2,y,dp(4),p);}
        }
    }
}