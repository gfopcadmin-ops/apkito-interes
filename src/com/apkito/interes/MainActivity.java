package com.apkito.interes;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.apkito.uikit.Ui;

import java.util.ArrayList;

/**
 * Juros Compostos — simulador com aportes mensais, gráfico de evolução e tabela ano a ano.
 * APKito, com.apkito.interes.
 */
public class MainActivity extends Activity {
    private static final int C1 = 0xFF047857, C2 = 0xFF22C55E;
    private static final int DARK = 0xFF0A231C, AMBER = 0xFFFDE047, MINT = 0xFF86EFAC;

    private Ui ui;
    private EditText ini, aporte, taxa, prazo;
    private LinearLayout out;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ui = new Ui(this);
        ui.statusBar(C1);
        LinearLayout root = ui.col();
        root.addView(ui.hero("APKito · Educación financiera", "Interés compuesto",
                "Descubre cuánto puede rentabilizar tu dinero con aportaciones mensuales y el efecto bola de nieve.", C1, C2));
        LinearLayout body = ui.body();
        root.addView(body);

        LinearLayout form = ui.card();
        form.addView(ui.tv("Su simulación", 17, ui.ink, true));

        form.addView(ui.tv("Importe inicial ($)", 13, ui.muted, false), ui.match(10));
        ini = (EditText) ui.input("P. ej.: 1000,00", false);
        ini.setText("1000,00");
        form.addView(ini, ui.match(6));

        form.addView(ui.tv("Aportación mensual ($)", 13, ui.muted, false), ui.match(10));
        aporte = (EditText) ui.input("P. ej.: 300,00", false);
        aporte.setText("300,00");
        form.addView(aporte, ui.match(6));

        form.addView(ui.tv("Tipo de interés (% mensual)", 13, ui.muted, false), ui.match(10));
        taxa = (EditText) ui.input("P. ej.: 0,85", false);
        taxa.setText("0,85");
        form.addView(taxa, ui.match(6));

        form.addView(ui.tv("Plazo (meses)", 13, ui.muted, false), ui.match(10));
        prazo = (EditText) ui.input("P. ej.: 120", true);
        prazo.setText("120");
        form.addView(prazo, ui.match(6));
        body.addView(form);

        TextView calc = ui.button("Simular rendimiento", C1, C2);
        calc.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { calc(); } });
        body.addView(calc);

        out = ui.col();
        body.addView(out);

        LinearLayout rules = ui.card();
        rules.addView(ui.tv("Cómo funciona el cálculo", 16, ui.ink, true));
        rules.addView(rule("Intereses compuestos", "Cada mes, el saldo devenga el tipo de interés indicado y la aportación se realiza al final del mes. El mes siguiente, el rendimiento también se aplica a los intereses anteriores."));
        rules.addView(rule("Tipo mensual", "Para convertir un tipo anual en mensual, utilice el tipo equivalente: (1 + anual)^(1/12) − 1. Ej.: 10 % anual ≈ 0,797 % mensual."));
        rules.addView(rule("Tipo real vs. tipo nominal", "Si la inflación del período es del 5 % anual y la rentabilidad nominal del 10 %, la ganancia real es de aproximadamente el 4,8 %. Siempre hay que fijarse en el poder adquisitivo."));
        rules.addView(rule("IR e IOF", "Los rendimientos de renta fija están sujetos a un tipo impositivo regresivo sobre la renta (del 22,5 % al 15 %) y al impuesto sobre operaciones financieras (IOF) durante los primeros 30 días. Este simulador muestra el importe bruto."));
        body.addView(rules);

        TextView foot = ui.tv("Elaborado por APKito · Simulación educativa, no constituye una recomendación de inversión. La rentabilidad pasada no garantiza resultados futuros.", 12, ui.muted, false);
        foot.setPadding(0, ui.dp(14), 0, 0);
        body.addView(foot);

        setContentView(ui.scroll(root));
        calc();
    }

    private LinearLayout rule(String t, String d) {
        LinearLayout c = ui.col();
        c.setPadding(0, ui.dp(8), 0, 0);
        c.addView(ui.tv(t, 14.5f, ui.ink, true));
        c.addView(ui.tv(d, 13, ui.muted, false));
        return c;
    }

    private void kv(LinearLayout box, String k, String v, int col, boolean bold) {
        LinearLayout r = ui.row();
        r.setPadding(0, ui.dp(6), 0, ui.dp(6));
        r.addView(ui.tv(k, 13.5f, 0xFFB5D8C8, false), ui.weight(1f));
        TextView c = ui.tv(v, 14.5f, col, bold);
        c.setGravity(Gravity.END);
        r.addView(c);
        box.addView(r);
    }

    private void calc() {
        out.removeAllViews();
        double pv = Ui.parse(ini.getText().toString());
        double pmt = Ui.parse(aporte.getText().toString());
        double i = Ui.parse(taxa.getText().toString());
        double nRaw = Ui.parse(prazo.getText().toString());
        if (!(pv >= 0) && !(pmt > 0)) { pv = 0; }
        if (!(pv > 0) && !(pmt > 0)) { ui.toast("Indique un importe inicial o una aportación mensual"); return; }
        if (pmt != pmt || pmt < 0) pmt = 0;
        if (!(i >= 0)) { ui.toast("Indique el tipo de interés (% mensual)"); return; }
        int n = (int) Math.round(nRaw);
        if (n < 1 || n > 600) { ui.toast("Plazo: de 1 a 600 meses"); return; }
        if (i > 100) { ui.toast("Tipo de interés demasiado alto (máx. 100 % mensual)"); return; }
        double r = i / 100.0;

        ArrayList<Double> yrInv = new ArrayList<>(), yrJur = new ArrayList<>();
        double saldo = pv, investido = pv;
        double nextYearInv = pv, nextYearBal = pv;
        for (int m = 1; m <= n; m++) {
            saldo = saldo * (1 + r) + pmt;
            investido += pmt;
            if (m % 12 == 0 || m == n) {
                yrInv.add(investido);
                yrJur.add(Math.max(0, saldo - investido));
            }
        }
        double juros = saldo - investido;

        LinearLayout p = ui.panel(DARK, 26, 18);
        p.setLayoutParams(ui.match(16));
        p.addView(ui.tv("IMPORTE FINAL EN" + n + "MESES", 11.5f, 0xFFB5D8C8, true));
        TextView big = ui.tv(Ui.brl(saldo), 31, AMBER, true);
        big.setPadding(0, ui.dp(4), 0, ui.dp(2));
        p.addView(big);
        p.addView(ui.tv("Usted ha invertido" + Ui.brl(investido) + "y ha ganado" + Ui.brl(juros) + "en intereses", 12.5f, 0xFFB5D8C8, false));
        p.addView(ui.divider());
        kv(p, "Total invertido (inicial + aportaciones)", Ui.brl(investido), 0xFFFFFFFF, false);
        kv(p, "Intereses devengados", Ui.brl(juros), MINT, true);
        kv(p, "Rendimiento sobre el importe invertido", investido > 0 ? Ui.num(juros / investido * 100, 1) + "%" : "—", 0xFFFFFFFF, false);
        p.addView(ui.tv("Importes brutos, sin deducir el IRPF/IOF. Intereses calculados mes a mes con aportación al final de cada mes.", 12, 0xFFB5D8C8, false));
        out.addView(p);

        // chart card
        LinearLayout ch = ui.card();
        ch.addView(ui.tv("Evolución año a año", 15.5f, ui.ink, true));
        ch.addView(ui.tv("Parte inferior: dinero invertido. Parte superior: intereses acumulados.", 12.5f, ui.muted, false), ui.match(4));
        int years = yrInv.size();
        double[] inv = new double[years], jur = new double[years];
        for (int k = 0; k < years; k++) { inv[k] = yrInv.get(k); jur[k] = yrJur.get(k); }
        ChartView cv = new ChartView(this, inv, jur);
        int h = ui.dp(years > 15 ? 190 : 170);
        ch.addView(cv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, h) {{ topMargin = ui.dp(10); }});
        out.addView(ch);

        // table
        LinearLayout tb = ui.card();
        tb.addView(ui.tv("Tabla detallada", 15.5f, ui.ink, true));
        LinearLayout hd = ui.row();
        hd.setPadding(0, ui.dp(10), 0, ui.dp(6));
        hd.addView(ui.tv("Periodo", 12, ui.muted, true), ui.weight(0.8f));
        hd.addView(ui.tv("Invertido", 12, ui.muted, true), ui.weight(1.1f));
        hd.addView(ui.tv("Intereses", 12, ui.muted, true), ui.weight(1.1f));
        hd.addView(ui.tv("Total", 12, ui.muted, true), ui.weight(1.1f));
        tb.addView(hd);
        int step = years <= 15 ? 1 : (int) Math.ceil(years / 12.0);
        for (int k = 0; k < years; k++) {
            if (k % step != 0 && k != years - 1) continue;
            LinearLayout tr = ui.row();
            tr.setPadding(0, ui.dp(5), 0, ui.dp(5));
            int months = Math.min(n, (k + 1) * 12);
            tr.addView(ui.tv((k + 1) + "º año", 12.5f, ui.ink, false), ui.weight(0.8f));
            tr.addView(ui.tv(Ui.brl(inv[k]), 12.5f, ui.muted, false), ui.weight(1.1f));
            tr.addView(ui.tv(Ui.brl(jur[k]), 12.5f, ui.ok, false), ui.weight(1.1f));
            tr.addView(ui.tv(Ui.brl(inv[k] + jur[k]), 12.5f, ui.ink, true), ui.weight(1.1f));
            tb.addView(tr);
            View dv = new View(this);
            dv.setBackgroundColor(ui.line);
            tb.addView(dv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, ui.dp(1)));
        }
        out.addView(tb);
        out.requestFocus();
    }

    /** Stacked bar chart: invested (bottom, teal) + interest (top, amber). */
    static class ChartView extends View {
        private final double[] inv, jur;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);

        ChartView(Context c, double[] inv, double[] jur) {
            super(c);
            this.inv = inv; this.jur = jur;
            tp.setColor(0xFF7C7287);
            tp.setTextSize(11 * c.getResources().getDisplayMetrics().scaledDensity);
            tp.setTypeface(Typeface.create("medio-sans-serif", Typeface.NORMAL));
            tp.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            int n = inv.length;
            if (n == 0) return;
            float w = getWidth(), h = getHeight();
            float left = 4, right = w - 4, top = 6, bottom = h - 22;
            double max = 1;
            for (int i = 0; i < n; i++) max = Math.max(max, inv[i] + jur[i]);
            float slot = (right - left) / n;
            float bw = Math.max(4, Math.min(slot * 0.62f, 44));
            for (int i = 0; i < n; i++) {
                float x = left + i * slot + (slot - bw) / 2f;
                float totalH = (float) ((inv[i] + jur[i]) / max * (bottom - top));
                float invH = (float) (inv[i] / max * (bottom - top));
                float jurH = totalH - invH;
                float yBottom = bottom, yInv = bottom - invH, yTop = yInv - jurH;
                // invested part
                p.setColor(0xFF0D9488);
                c.drawRoundRect(new RectF(x, yInv, x + bw, yBottom), 6, 6, p);
                // interest part
                if (jurH > 1) {
                    p.setColor(0xFFFBBF24);
                    c.drawRoundRect(new RectF(x, yTop, x + bw, yInv + 2), 6, 6, p);
                }
                // label
                if (n <= 12 || i == 0 || i == n - 1 || i % (n <= 24 ? 2 : 5) == 0) {
                    String lab = (i + 1) + (i == n - 1 && n == 1 ? "º año" : "");
                    if (i == n - 1 && n > 1) lab = "año" + (i + 1);
                    c.drawText(lab, x + bw / 2f, h - 5, tp);
                }
            }
        }
    }
}
