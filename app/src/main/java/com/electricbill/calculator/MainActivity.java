package com.electricbill.calculator;

import android.app.Activity;
import android.os.Bundle;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.NumberFormat;
import java.util.Locale;

public class MainActivity extends Activity {

    private final int BG = Color.rgb(244,247,251);
    private final int TEXT = Color.rgb(23,32,51);
    private final int MUTED = Color.rgb(100,116,139);
    private final int PRIMARY = Color.rgb(37,99,235);
    private final int DARK = Color.rgb(17,24,39);
    private final int LINE = Color.rgb(226,232,240);
    private final int SALON = Color.rgb(139,92,246);
    private final int ACADEMY = Color.rgb(6,182,212);

    private EditText totalBill, baseFee, salonPrev, salonCurr, academyPrev, academyCurr;
    private TextView salonAmount, academyAmount;
    private TextView salonUseText, academyUseText, salonRatioText, academyRatioText;
    private TextView salonBasicText, academyBasicText, salonOtherText, academyOtherText;
    private SharedPreferences prefs;
    private boolean formatting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window w = getWindow();
        w.setStatusBarColor(DARK);
        w.setNavigationBarColor(Color.WHITE);

        prefs = getSharedPreferences("electric_bill", Context.MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(18), dp(16), dp(36));
        scroll.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));

        root.addView(makeHeader());
        root.addView(space(14));

        LinearLayout billCard = card();
        billCard.addView(sectionTitle("1", "청구서 금액 입력"));
        TextView billGuide = text("전기요금 고지서에 적힌 금액을 그대로 입력하세요.", 12, MUTED, false);
        billGuide.setPadding(0, 0, 0, dp(14));
        billCard.addView(billGuide);

        totalBill = moneyInput("예: 99,690");
        billCard.addView(fieldBlock("전체 전기요금 (청구서 총액)", totalBill));
        billCard.addView(space(13));

        baseFee = moneyInput("예: 24,640");
        billCard.addView(fieldBlock("기본료 (청구서 기본요금)", baseFee));
        root.addView(billCard);

        root.addView(space(14));

        LinearLayout meterCard = card();
        meterCard.addView(sectionTitle("2", "계량기 숫자 입력"));
        TextView meterGuide = text("각 계량기의 전달 숫자와 이번달 숫자를 입력하세요.", 12, MUTED, false);
        meterGuide.setPadding(0, 0, 0, dp(14));
        meterCard.addView(meterGuide);

        meterCard.addView(businessTitle("미용실", SALON));
        LinearLayout salonRow = horizontal();
        salonPrev = moneyInput("전달 숫자");
        salonCurr = moneyInput("이번달 숫자");
        salonRow.addView(meterField("전달 검침값", salonPrev), weight());
        salonRow.addView(space(10));
        salonRow.addView(meterField("이번달 검침값", salonCurr), weight());
        meterCard.addView(salonRow);

        meterCard.addView(space(18));
        meterCard.addView(businessTitle("학원", ACADEMY));
        LinearLayout academyRow = horizontal();
        academyPrev = moneyInput("전달 숫자");
        academyCurr = moneyInput("이번달 숫자");
        academyRow.addView(meterField("전달 검침값", academyPrev), weight());
        academyRow.addView(space(10));
        academyRow.addView(meterField("이번달 검침값", academyCurr), weight());
        meterCard.addView(academyRow);

        meterCard.addView(space(16));
        TextView fixed = text("기본료 배분   미용실 60%  ·  학원 40%", 14, TEXT, true);
        fixed.setPadding(dp(14), dp(13), dp(14), dp(13));
        fixed.setBackground(roundRect(Color.rgb(248,250,252), LINE, 14));
        meterCard.addView(fixed);
        root.addView(meterCard);

        root.addView(space(14));
        Button calc = new Button(this);
        calc.setText("전기세 계산하기");
        calc.setTextColor(Color.WHITE);
        calc.setTextSize(18);
        calc.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        calc.setAllCaps(false);
        calc.setPadding(dp(12), dp(16), dp(12), dp(16));
        calc.setBackground(roundRect(PRIMARY, PRIMARY, 16));
        calc.setOnClickListener(v -> calculate());
        root.addView(calc, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        root.addView(space(14));
        root.addView(resultCard());

        root.addView(space(12));
        TextView note = text("계산식: 기본료는 미용실 60%·학원 40%로 고정하고, 나머지 요금은 두 계량기의 실제 사용량 비율로 자동 배분합니다.", 12, MUTED, false);
        note.setLineSpacing(0, 1.25f);
        root.addView(note);

        setContentView(scroll);
        restoreInputs();
        requestHomeShortcutOnce();
    }

    private void requestHomeShortcutOnce() {
        if (prefs.getBoolean("shortcut_requested", false)) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ShortcutManager shortcutManager = getSystemService(ShortcutManager.class);
            if (shortcutManager != null && shortcutManager.isRequestPinShortcutSupported()) {
                Intent launchIntent = new Intent(this, MainActivity.class);
                launchIntent.setAction(Intent.ACTION_MAIN);
                ShortcutInfo shortcut = new ShortcutInfo.Builder(this, "electric_bill_home")
                        .setShortLabel("전기세 산정")
                        .setLongLabel("전기세 산정")
                        .setIcon(Icon.createWithResource(this, R.drawable.ic_launcher))
                        .setIntent(launchIntent)
                        .build();
                shortcutManager.requestPinShortcut(shortcut, null);
            }
        }
        prefs.edit().putBoolean("shortcut_requested", true).apply();
    }

    private View makeHeader() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(22), dp(20), dp(22));
        box.setBackground(roundRect(DARK, DARK, 24));
        TextView title = text("⚡ 전기세 산정", 30, Color.WHITE, true);
        TextView sub = text("고지서 금액과 계량기 숫자만 입력하면 자동 계산됩니다", 13, Color.rgb(209,213,219), false);
        sub.setPadding(0, dp(7), 0, 0);
        box.addView(title);
        box.addView(sub);
        return box;
    }

    private LinearLayout fieldBlock(String title, EditText input) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView t = label(title);
        t.setTextSize(14);
        box.addView(t);
        box.addView(input);
        return box;
    }

    private LinearLayout meterField(String title, EditText input) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView t = label(title);
        t.setTextSize(13);
        box.addView(t);
        box.addView(input);
        return box;
    }

    private TextView businessTitle(String name, int color) {
        TextView t = text("●  " + name, 15, TEXT, true);
        t.setPadding(0, 0, 0, dp(9));
        return t;
    }

    private LinearLayout resultCard() {
        LinearLayout box = card();
        box.addView(sectionTitle("3", "이번 달 정산 결과"));

        LinearLayout resultRow = horizontal();
        LinearLayout salon = resultBox(SALON, "미용실 부담액");
        salonAmount = text("0원", 28, TEXT, true);
        salonAmount.setPadding(0, dp(7), 0, 0);
        salon.addView(salonAmount);

        LinearLayout academy = resultBox(ACADEMY, "학원 부담액");
        academyAmount = text("0원", 28, TEXT, true);
        academyAmount.setPadding(0, dp(7), 0, 0);
        academy.addView(academyAmount);

        resultRow.addView(salon, weight());
        resultRow.addView(space(10));
        resultRow.addView(academy, weight());
        box.addView(resultRow);

        box.addView(space(16));
        box.addView(divider());
        box.addView(detailHeader());

        salonUseText = newDetailValue(); academyUseText = newDetailValue();
        box.addView(detailRow("사용량", salonUseText, academyUseText));
        salonRatioText = newDetailValue(); academyRatioText = newDetailValue();
        box.addView(detailRow("사용 비율", salonRatioText, academyRatioText));
        salonBasicText = newDetailValue(); academyBasicText = newDetailValue();
        box.addView(detailRow("기본료", salonBasicText, academyBasicText));
        salonOtherText = newDetailValue(); academyOtherText = newDetailValue();
        box.addView(detailRow("나머지 요금", salonOtherText, academyOtherText));

        Button reset = new Button(this);
        reset.setText("입력값 초기화");
        reset.setAllCaps(false);
        reset.setTextColor(TEXT);
        reset.setTextSize(14);
        reset.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        reset.setBackground(roundRect(Color.rgb(238,241,245), Color.rgb(238,241,245), 13));
        reset.setOnClickListener(v -> resetInputs());
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.topMargin = dp(15);
        box.addView(reset, rp);
        return box;
    }

    private LinearLayout detailHeader() {
        LinearLayout row = horizontal();
        row.setPadding(0, dp(10), 0, dp(8));
        TextView a = text("구분", 11, MUTED, true);
        TextView b = text("미용실", 11, MUTED, true); b.setGravity(Gravity.END);
        TextView c = text("학원", 11, MUTED, true); c.setGravity(Gravity.END);
        row.addView(a, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.25f));
        row.addView(b, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, .9f));
        row.addView(c, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, .9f));
        return row;
    }

    private LinearLayout detailRow(String name, TextView left, TextView right) {
        LinearLayout row = horizontal();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));
        TextView n = text(name, 13, TEXT, false);
        row.addView(n, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.25f));
        row.addView(left, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, .9f));
        row.addView(right, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, .9f));
        return row;
    }

    private TextView newDetailValue() {
        TextView t = text("0", 13, TEXT, true);
        t.setGravity(Gravity.END);
        return t;
    }

    private LinearLayout resultBox(int accent, String name) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(15), dp(15), dp(15), dp(15));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.WHITE);
        gd.setCornerRadius(dp(18));
        gd.setStroke(dp(2), accent);
        box.setBackground(gd);
        box.addView(text(name, 14, TEXT, true));
        return box;
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(18), dp(18), dp(18));
        box.setBackground(roundRect(Color.WHITE, LINE, 20));
        return box;
    }

    private TextView sectionTitle(String number, String title) {
        TextView t = text(number + "   " + title, 18, TEXT, true);
        t.setPadding(0, 0, 0, dp(8));
        return t;
    }

    private TextView label(String s) {
        TextView t = text(s, 13, Color.rgb(71,85,105), true);
        t.setPadding(0, 0, 0, dp(7));
        return t;
    }

    private EditText moneyInput(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(Color.rgb(148,163,184));
        e.setTextColor(TEXT);
        e.setTextSize(18);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setPadding(dp(14), dp(13), dp(14), dp(13));
        e.setBackground(roundRect(Color.WHITE, Color.rgb(203,213,225), 13));
        e.addTextChangedListener(new CommaWatcher(e));
        return e;
    }

    private class CommaWatcher implements TextWatcher {
        private final EditText edit;
        CommaWatcher(EditText e) { edit = e; }
        public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
        public void onTextChanged(CharSequence s, int st, int b, int c) {}
        public void afterTextChanged(Editable s) {
            if (formatting) return;
            String raw = s.toString().replace(",", "").trim();
            if (raw.isEmpty()) return;
            try {
                formatting = true;
                long value = Long.parseLong(raw);
                String f = NumberFormat.getIntegerInstance(Locale.KOREA).format(value);
                edit.setText(f);
                edit.setSelection(f.length());
            } catch (Exception ignored) {
            } finally {
                formatting = false;
            }
        }
    }

    private void calculate() {
        long total = value(totalBill);
        long base = value(baseFee);
        long sp = value(salonPrev), sc = value(salonCurr);
        long ap = value(academyPrev), ac = value(academyCurr);

        if (total <= 0) { toast("전체 전기요금을 입력해 주세요."); return; }
        if (base < 0 || base > total) { toast("기본료를 확인해 주세요."); return; }
        if (sc < sp || ac < ap) { toast("이번달 검침값은 전달 검침값보다 작을 수 없습니다."); return; }

        long su = sc - sp;
        long au = ac - ap;
        long totalUse = su + au;
        if (totalUse <= 0) { toast("계량기 사용량을 확인해 주세요."); return; }

        long other = total - base;
        double sr = (double) su / totalUse;
        double ar = 1.0 - sr;
        long sb = Math.round(base * 0.60);
        long ab = base - sb;
        long so = Math.round(other * sr);
        long ao = other - so;
        long sf = sb + so;
        long af = ab + ao;

        salonAmount.setText(won(sf));
        academyAmount.setText(won(af));
        salonUseText.setText(number(su));
        academyUseText.setText(number(au));
        salonRatioText.setText(percent(sr));
        academyRatioText.setText(percent(ar));
        salonBasicText.setText(won(sb));
        academyBasicText.setText(won(ab));
        salonOtherText.setText(won(so));
        academyOtherText.setText(won(ao));
        saveInputs();
        toast("계산이 완료되었습니다.");
    }

    private void saveInputs() {
        prefs.edit()
            .putString("totalBill", totalBill.getText().toString())
            .putString("baseFee", baseFee.getText().toString())
            .putString("salonPrev", salonPrev.getText().toString())
            .putString("salonCurr", salonCurr.getText().toString())
            .putString("academyPrev", academyPrev.getText().toString())
            .putString("academyCurr", academyCurr.getText().toString())
            .apply();
    }

    private void restoreInputs() {
        totalBill.setText(prefs.getString("totalBill", ""));
        baseFee.setText(prefs.getString("baseFee", ""));
        salonPrev.setText(prefs.getString("salonPrev", ""));
        salonCurr.setText(prefs.getString("salonCurr", ""));
        academyPrev.setText(prefs.getString("academyPrev", ""));
        academyCurr.setText(prefs.getString("academyCurr", ""));
    }

    private void resetInputs() {
        totalBill.setText("");
        baseFee.setText("");
        salonPrev.setText("");
        salonCurr.setText("");
        academyPrev.setText("");
        academyCurr.setText("");
        salonAmount.setText("0원");
        academyAmount.setText("0원");
        salonUseText.setText("0");
        academyUseText.setText("0");
        salonRatioText.setText("0%");
        academyRatioText.setText("0%");
        salonBasicText.setText("0원");
        academyBasicText.setText("0원");
        salonOtherText.setText("0원");
        academyOtherText.setText("0원");
        boolean shortcut = prefs.getBoolean("shortcut_requested", false);
        prefs.edit().clear().putBoolean("shortcut_requested", shortcut).apply();
    }

    private long value(EditText e) {
        String s = e.getText().toString().replace(",", "").trim();
        if (s.isEmpty()) return 0;
        try { return Long.parseLong(s); }
        catch (Exception ex) { return 0; }
    }

    private String number(long n) {
        return NumberFormat.getIntegerInstance(Locale.KOREA).format(n);
    }

    private String won(long n) {
        return number(n) + "원";
    }

    private String percent(double n) {
        double v = Math.round(n * 1000.0) / 10.0;
        if (Math.abs(v - Math.rint(v)) < 0.0001) return ((long)Math.rint(v)) + "%";
        return String.format(Locale.KOREA, "%.1f%%", v);
    }

    private LinearLayout horizontal() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    private LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(LINE);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));
        return v;
    }

    private View space(int n) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(n), dp(n)));
        return v;
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private GradientDrawable roundRect(int fill, int stroke, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(radiusDp));
        gd.setStroke(dp(1), stroke);
        return gd;
    }

    private int dp(int n) {
        return (int)(n * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
