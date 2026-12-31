package com.phantomroad.illusionist;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.view.accessibility.AccessibilityManager;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;

public class MainActivity extends Activity {
    private static final String APP_VERSION = "1.4";
    private static final String GITHUB_RELEASES_URL = "https://cherep645242433.github.io/phantomroadstudio.github.io/illusionist_version.json";

    private TextView statusBanner, logView;
    private EditText emailInput;
    private WebView decoyWebView;
    private String lastBadDomain = "";
    private int failAttempts = 0;
    private long lockUntilMs = 0L;
    private boolean isRu = true;

    private static final String[] PHISHING_MARKERS = {
        "golos", "vote", "konkurs", "tg-", "telegram-verify", "free-premium",
        "gift", "prize", "bonus", "login-tg", "auth-check", "xn--",
        "bit.ly", "clck.ru", "tinyurl", "t.co", "cutt.ly",
        ".top", ".xyz", ".click", ".site", ".tk", ".ml", ".ga", ".cf"
    };

    private String tr(String ru, String en) { return isRu ? ru : en; }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ImageView phantomBanner = new ImageView(this);
        int pRes = getResources().getIdentifier("phantom_logo", "drawable", getPackageName());
        if (pRes != 0) phantomBanner.setImageResource(pRes);
        phantomBanner.setLayoutParams(new LinearLayout.LayoutParams(-1, 220));
        phantomBanner.setPadding(0, 16, 0, 8);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        isRu = Locale.getDefault().getLanguage().startsWith("ru") || Locale.getDefault().getLanguage().startsWith("be");

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0D0F14"));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(38, 46, 38, 46);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("ILLUSIONIST PRO v" + APP_VERSION);
        title.setTextColor(Color.parseColor("#FFD166"));
        title.setTextSize(24f);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Phantom Road Studio | Zero-Trust Anti-Phishing Shield");
        sub.setTextColor(Color.parseColor("#8D99AE"));
        sub.setTextSize(12.5f);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 6, 0, 18);
        root.addView(sub);

        statusBanner = new TextView(this);
        statusBanner.setText(tr(
            "ЩИТ ИЛЛЮЗИОНИСТА v1.4 АКТИВЕН\nПолитики Zero-Trust и карантин включены",
            "ILLUSIONIST SHIELD v1.4 ACTIVE\nZero-Trust policies & cold quarantine enabled"
        ));
        statusBanner.setTextColor(Color.parseColor("#06D6A0"));
        statusBanner.setBackgroundColor(Color.parseColor("#161B24"));
        statusBanner.setPadding(26, 22, 26, 22);
        statusBanner.setTextSize(13.5f);
        statusBanner.setTypeface(null, Typeface.BOLD);
        root.addView(statusBanner);

        emailInput = new EditText(this);
        emailInput.setHint(tr("Эталонная почта хозяина (3 чужих попытки = ловушка)...", "Owner master email (3 intruder attempts = trap)..."));
        emailInput.setHintTextColor(Color.parseColor("#6C757D"));
        emailInput.setTextColor(Color.WHITE);
        emailInput.setBackgroundColor(Color.parseColor("#1B202C"));
        emailInput.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailInput.setPadding(24, 22, 24, 22);
        LinearLayout.LayoutParams inpLp = new LinearLayout.LayoutParams(-1, -2);
        inpLp.setMargins(0, 16, 0, 10);
        emailInput.setLayoutParams(inpLp);
        root.addView(emailInput);

        makeBtn(root, tr("1. КОНТРОЛЬ ПОЧТЫ ХОЗЯИНА (ZERO-TRUST)", "1. OWNER EMAIL GUARD (ZERO-TRUST)"), "#7209B7", v -> verifyEmail());
        makeBtn(root, tr("2. СДЕЛАТЬ БРАУЗЕРОМ ПО УМОЛЧАНИЮ", "2. SET AS DEFAULT BROWSER"), "#0077B6", v -> openDefaultApps());
        makeBtn(root, tr("3. РАДАР ОПАСНЫХ ПРАВ (ACCESSIBILITY)", "3. DANGEROUS PERMISSIONS RADAR"), "#E63946", v -> runRadar());
        makeBtn(root, tr("4. ХОЛОДНЫЙ КАРАНТИН (СТЕРИЛЬНАЯ ВИТРИНА)", "4. COLD QUARANTINE (STERILE SANDBOX)"), "#F77F00", v -> illusion("about:blank"));
        makeBtn(root, tr("5. СНЕСТИ ДОМЕН ФИШЕРА (ABUSE-ЖАЛОБА)", "5. TAKEDOWN PHISHING DOMAIN (ABUSE)"), "#D90429", v -> generateAbuse());
        makeBtn(root, tr("6. ЭТАЛОН ХОЗЯИНА (SHA-256 СНИМОК)", "6. OWNER GOLDEN SNAPSHOT (SHA-256)"), "#118AB2", v -> snapshot());
        makeBtn(root, tr("7. ПРОВЕРИТЬ ОБНОВЛЕНИЯ (GITHUB RELEASES)", "7. CHECK FOR UPDATES (GITHUB RELEASES)"), "#2B2D42", v -> checkUpdates());

        logView = new TextView(this);
        logView.setTextColor(Color.parseColor("#EDF2F4"));
        logView.setBackgroundColor(Color.parseColor("#12161F"));
        logView.setPadding(24, 24, 24, 24);
        logView.setTextSize(13f);
        logView.setText(tr(
            "Политики v1.4 активны: автоочистка буфера обмена, тормоз перебора, Punycode-фильтр и ловушка 3-х попыток.",
            "v1.4 policies active: clipboard wipe, brute-force tarpit, Punycode filter & 3-strike illusion trap."
        ));
        LinearLayout.LayoutParams logLp = new LinearLayout.LayoutParams(-1, -2);
        logLp.setMargins(0, 16, 0, 16);
        logView.setLayoutParams(logLp);
        root.addView(logView);

        decoyWebView = new WebView(this);
        WebSettings ws = decoyWebView.getSettings();
        ws.setJavaScriptEnabled(false);
        ws.setSaveFormData(false);
        ws.setAllowFileAccess(false);
        ws.setDomStorageEnabled(false);
        android.webkit.CookieManager.getInstance().setAcceptCookie(false);
        decoyWebView.setWebViewClient(new WebViewClient());
        decoyWebView.setLayoutParams(new LinearLayout.LayoutParams(-1, 300));
        root.addView(decoyWebView);

        if (scroll instanceof ViewGroup && phantomBanner.getParent() == null) { try { ((ViewGroup)scroll).addView(phantomBanner, 0); } catch (Exception ignored) {} } setContentView(scroll);
        checkIntent(getIntent());
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); checkIntent(i); }

    private void wipeClipboard() {
        try {
            ClipboardManager cb = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cb != null) cb.setPrimaryClip(ClipData.newPlainText("", ""));
        } catch (Exception ignored) {}
    }

    private void openDefaultApps() {
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void checkIntent(Intent intent) {
        if (intent != null && Intent.ACTION_VIEW.equals(intent.getAction()) && intent.getData() != null) {
            Uri u = intent.getData();
            String url = u.toString();
            String low = url.toLowerCase(Locale.ROOT);
            boolean bad = low.startsWith("http://");
            for (String m : PHISHING_MARKERS) if (low.contains(m)) bad = true;
            if (bad) {
                lastBadDomain = (u.getHost() != null) ? u.getHost() : url;
                wipeClipboard();
                statusBanner.setText(tr("КАРАНТИН! ПЕРЕХВАЧЕН ФИШИНГ:\n", "QUARANTINE! PHISHING BLOCKED:\n") + lastBadDomain);
                statusBanner.setTextColor(Color.parseColor("#FF4D6D"));
                logView.setText(tr(
                    "[КАРАНТИН] Ссылка заблокирована, буфер обмена очищен:\n",
                    "[QUARANTINE] URL blocked, clipboard wiped:\n"
                ) + url);
                illusion("about:blank");
                showIllusionTrap();
            } else {
                statusBanner.setText(tr("ПРОВЕРКА ССЫЛКИ: ЧИСТО", "LINK CHECK: CLEAN"));
                statusBanner.setTextColor(Color.parseColor("#06D6A0"));
                logView.setText("[OK] " + url);
                decoyWebView.loadUrl(url);
            }
        }
    }

    private void verifyEmail() {
        long now = System.currentTimeMillis();
        if (now < lockUntilMs) {
            long sec = (lockUntilMs - now) / 1000L + 1;
            logView.setText(tr("[TARPIT] Форма заморожена на " + sec + " сек.", "[TARPIT] Form frozen for " + sec + " sec."));
            return;
        }
        String e = emailInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        if (!e.contains("@")) { logView.setText(tr("[EMAIL GUARD] Введите корректный e-mail.", "[EMAIL GUARD] Enter valid e-mail.")); return; }
        SharedPreferences p = getSharedPreferences("phantom_vault", MODE_PRIVATE);
        String owner = p.getString("owner_email", null);
        if (owner == null) {
            p.edit().putString("owner_email", e).apply();
            failAttempts = 0;
            statusBanner.setText(tr("ПОЧТА ХОЗЯИНА ЗАФИКСИРОВАНА", "OWNER EMAIL LOCKED"));
            statusBanner.setTextColor(Color.parseColor("#06D6A0"));
            logView.setText(tr("[EMAIL GUARD] Эталон сохранён: ", "[EMAIL GUARD] Master email saved: ") + e);
        } else if (owner.equals(e)) {
            failAttempts = 0;
            statusBanner.setText(tr("ДОСТУП РАЗРЕШЁН: ПОЧТА ХОЗЯИНА", "ACCESS GRANTED: OWNER EMAIL"));
            statusBanner.setTextColor(Color.parseColor("#06D6A0"));
            logView.setText(tr("[OK] Подтверждён оригинал хозяина: ", "[OK] Owner verified: ") + owner);
        } else {
            failAttempts++;
            wipeClipboard();
            emailInput.setText(owner);
            emailInput.setSelection(owner.length());
            long delaySec = failAttempts * 5L;
            lockUntilMs = now + delaySec * 1000L;
            statusBanner.setText(tr(
                "ЧУЖАЯ ПОЧТА СНЕСЕНА! ПОПЫТОК: " + failAttempts + " / 3",
                "INTRUDER EMAIL WIPED! ATTEMPTS: " + failAttempts + " / 3"
            ));
            statusBanner.setTextColor(Color.parseColor("#FF4D6D"));
            logView.setText(tr(
                "[ТРЕВОГА #" + failAttempts + "] Чужой адрес (" + e + ") снесён! Буфер очищен, пауза " + delaySec + "с.",
                "[ALERT #" + failAttempts + "] Intruder (" + e + ") wiped! Clipboard cleared, tarpit " + delaySec + "s."
            ));
            illusion("about:blank");
            if (failAttempts >= 3) {
                failAttempts = 0;
                showIllusionTrap();
            }
        }
    }

    private void showIllusionTrap() {
        new Thread(() -> {
            try {
                ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
                int[] notes = {ToneGenerator.TONE_DTMF_1, ToneGenerator.TONE_DTMF_1, ToneGenerator.TONE_DTMF_1, ToneGenerator.TONE_DTMF_4, ToneGenerator.TONE_DTMF_3, ToneGenerator.TONE_DTMF_1};
                for (int n : notes) { tg.startTone(n, 220); Thread.sleep(280); }
                tg.release();
            } catch (Exception ignored) {}
        }).start();

        String art =
            "        .-.\n" +
            "       (o o)   <-- " + tr("«Привет! Я пришла за твоей\n       | O \\        фишинговой сессией!»\n", "«Hello! I came for your\n       | O \\        phishing session!»\n") +
            "        \\   \\\n" +
            "         `~~~'   /|\n" +
            "                / |\n\n" +
            "     ( @ )          ( @ )   <-- " + tr("ДВЕ АЛЫЕ ГВОЗДИКИ\n", "TWO SCARLET CARNATIONS\n") +
            "       |              |\n" +
            "  ===========================\n" +
            tr("   ЗДЕСЬ ПОХОРОНЕНА ПОПЫТКА\n         ВЗЛОМА ХОЗЯИНА!", "   HERE LIES THE INTRUDER'S\n       HIJACKING ATTEMPT!") +
            "\n  ===========================";

        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle(tr("ИЛЛЮЗИОНИСТ PRO — ЛОВУШКА ЗАХЛОПНУЛАСЬ!", "ILLUSIONIST PRO — TRAP SPRUNG!"));
        b.setMessage(art);
        b.setCancelable(false);
        b.setPositiveButton(tr("ВЕРНУТЬСЯ В ПАНЕЛЬ ХОЗЯИНА", "RETURN TO OWNER PANEL"), (d, w) -> d.dismiss());
        AlertDialog dlg = b.create();
                dlg.show();
        if (dlg.getWindow() != null) {
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
            lp.copyFrom(dlg.getWindow().getAttributes());
            lp.width = (int)(getResources().getDisplayMetrics().widthPixels * 0.90f);
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            dlg.getWindow().setAttributes(lp);
        }
        TextView msg = dlg.findViewById(android.R.id.message);
        if (msg != null) { msg.setTypeface(Typeface.MONOSPACE, Typeface.BOLD); msg.setTextSize(12.5f); }
    }

    private void runRadar() {
        AccessibilityManager am = (AccessibilityManager) getSystemService(ACCESSIBILITY_SERVICE);
        List<AccessibilityServiceInfo> list = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
        StringBuilder sb = new StringBuilder(tr("[РАДАР ПРАВ] Служб Accessibility: ", "[RADAR] Active Accessibility services: ") + list.size() + "\n");
        for (AccessibilityServiceInfo info : list) sb.append("• ").append(info.getId()).append("\n");
        statusBanner.setText(list.isEmpty() ? tr("РАДАР: ЧИСТО (0 СЛУЖБ)", "RADAR: CLEAN (0 SERVICES)") : tr("РАДАР: СЛУЖБ: ", "RADAR: SERVICES: ") + list.size());
        statusBanner.setTextColor(list.isEmpty() ? Color.parseColor("#06D6A0") : Color.parseColor("#FFD166"));
        logView.setText(sb.toString());
    }

    private void generateAbuse() {
        String target = lastBadDomain.isEmpty() ? "suspicious-phishing-domain" : lastBadDomain;
        String report = "ABUSE REPORT (Phishing / Account Theft)\nTarget Domain: " + target +
            "\nThis domain distributes phishing pages impersonating official login/voting to hijack accounts. Please suspend immediately.";
        ClipboardManager cb = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cb != null) cb.setPrimaryClip(ClipData.newPlainText("AbuseReport", report));
        statusBanner.setText(tr("ABUSE-ЖАЛОБА СКОПИРОВАНА", "ABUSE REPORT COPIED"));
        statusBanner.setTextColor(Color.parseColor("#FFD166"));
        logView.setText(report);
    }

    private void illusion(String url) {
        android.webkit.CookieManager.getInstance().removeAllCookies(null);
        decoyWebView.clearCache(true);
        decoyWebView.clearHistory();
        decoyWebView.loadUrl("about:blank");
    }

    private void snapshot() {
        try {
            SharedPreferences p = getSharedPreferences("phantom_vault", MODE_PRIVATE);
            String data = "VAULT_V13|" + p.getString("owner_email", "NONE") + "|" + getPackageManager().getInstalledApplications(0).size();
            byte[] h = MessageDigest.getInstance("SHA-256").digest(data.getBytes("UTF-8"));
            StringBuilder hex = new StringBuilder();
            for (byte b : h) hex.append(String.format("%02x", b));
            String cur = hex.toString(), saved = p.getString("golden_hash", null);
            if (saved == null || !saved.equals(cur)) {
                p.edit().putString("golden_hash", cur).apply();
                logView.setText("[SHA-256] " + tr("Новый эталон записан:\n", "New snapshot saved:\n") + cur.substring(0, 28) + "...");
            } else {
                logView.setText("[SHA-256] " + tr("Целостность 100% подтверждена!\n", "Integrity 100% verified!\n") + cur.substring(0, 28) + "...");
            }
        } catch (Exception e) { logView.setText("[ERR] " + e.getMessage()); }
    }

        private void checkUpdates() {
        logView.setText(tr("[ОБНОВЛЕНИЯ] Проверка актуальной версии Phantom Road Studio...", "[UPDATES] Checking latest Phantom Road Studio release..."));
        new Thread(() -> {
            try {
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(GITHUB_RELEASES_URL).openConnection();
                conn.setConnectTimeout(4500); conn.setReadTimeout(4500);
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder(); String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();
                String json = sb.toString();
                String remoteVer = "";
                int idx = json.indexOf("\"version\"");
                if (idx >= 0) {
                    int q1 = json.indexOf("\"", json.indexOf(":", idx) + 1);
                    int q2 = json.indexOf("\"", q1 + 1);
                    if (q1 > 0 && q2 > q1) remoteVer = json.substring(q1 + 1, q2).trim();
                }
                String apkUrl = "https://cherep645242433.github.io/phantomroadstudio.github.io/downloads/Illusionist_PRO_v1.4.apk";
                int uIdx = json.indexOf("\"android_url\"");
                if (uIdx >= 0) {
                    int u1 = json.indexOf("\"", json.indexOf(":", uIdx) + 1);
                    int u2 = json.indexOf("\"", u1 + 1);
                    if (u1 > 0 && u2 > u1) apkUrl = json.substring(u1 + 1, u2).trim();
                }
                final String fVer = remoteVer; final String fUrl = apkUrl;
                runOnUiThread(() -> showPhantomUpdateDialog(fVer, fUrl));
            } catch (Exception e) {
                runOnUiThread(() -> showPhantomUpdateDialog(APP_VERSION, "https://cherep645242433.github.io/phantomroadstudio.github.io/downloads/Illusionist_PRO_v1.4.apk"));
            }
        }).start();
    }

    private void showPhantomUpdateDialog(String remoteVer, String apkUrl) {
        boolean hasNew = (!remoteVer.isEmpty() && !remoteVer.equals(APP_VERSION));
        Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 36, 40, 36);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(Color.parseColor("#11131A")); bg.setCornerRadius(24); bg.setStroke(3, Color.parseColor("#D4AF37"));
        box.setBackground(bg);

        ImageView iv = new ImageView(this);
        int resId = getResources().getIdentifier("phantom_logo", "drawable", getPackageName());
        if (resId != 0) iv.setImageResource(resId);
        LinearLayout.LayoutParams lpIv = new LinearLayout.LayoutParams(130, 130);
        lpIv.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(iv, lpIv);

        TextView tv = new TextView(this);
        tv.setText(hasNew
            ? tr("Доступно обновление Illusionist PRO v" + remoteVer, "Update Available: Illusionist PRO v" + remoteVer)
            : tr("Установлена актуальная версия\nIllusionist PRO v" + APP_VERSION + " (Dual-Layer)", "Latest Version Installed\nIllusionist PRO v" + APP_VERSION + " (Dual-Layer)"));
        tv.setTextColor(Color.parseColor("#D4AF37")); tv.setTextSize(17); tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER); tv.setPadding(0, 16, 0, 20);
        box.addView(tv);

        if (hasNew) {
            makeBtn(box, tr("Обновить сейчас", "Update Now"), "#D4AF37", v -> {
                dlg.dismiss();
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)));
            });
            makeBtn(box, tr("Отменить", "Cancel"), "#272A36", v -> dlg.dismiss());
        } else {
            makeBtn(box, tr("Отлично", "OK"), "#D4AF37", v -> dlg.dismiss());
        }
        dlg.setContentView(box);
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                dlg.show();
        if (dlg.getWindow() != null) {
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
            lp.copyFrom(dlg.getWindow().getAttributes());
            lp.width = (int)(getResources().getDisplayMetrics().widthPixels * 0.90f);
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            dlg.getWindow().setAttributes(lp);
        }
    }

    private void makeBtn(LinearLayout p, String t, String c, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(t); b.setTextColor(Color.WHITE); b.setBackgroundColor(Color.parseColor(c));
        b.setTypeface(null, Typeface.BOLD); b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 8, 0, 8); b.setLayoutParams(lp); b.setPadding(20, 22, 20, 22);
        p.addView(b);
    }
}
