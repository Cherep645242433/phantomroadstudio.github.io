package com.phantomroad.illusionist;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.view.*;
import android.view.accessibility.AccessibilityManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;

public class MainActivity extends Activity {
    private static final String APP_VERSION = "2.4";
    private static final String SALT = "::PRS_FORTRESS_SALT_2027";
    private static final String GITHUB_RELEASES_URL = "https://cherep645242433.github.io/phantomroadstudio.github.io/illusionist_version.json";
    private static final String DEFAULT_APK_URL = "https://cherep645242433.github.io/phantomroadstudio.github.io/downloads/Illusionist_PRO_v2.4.apk";

    private TextView statusBanner, logView;
    private EditText emailInput;
    private WebView decoyWebView;
    private TextToSpeech tts;
    private String lastBadDomain = "";
    private int failAttempts = 0;
    private long lockUntilMs = 0L;
    private boolean isRu = true;

    private static final String[] PHISHING_MARKERS = {
        "http://", "golos", "vote", "konkurs", "tg-", "telegram-verify", "free-premium",
        "gift", "prize", "bonus", "login-tg", "auth-check", "xn--",
        "bit.ly", "clck.ru", "tinyurl", "t.co", "cutt.ly",
        ".top", ".xyz", ".click", ".site", ".tk", ".ml", ".ga", ".cf",
        ".exe", ".scr", ".bat", ".ps1", ".vbs", ".hta", ".msi"
    };

    private String tr(String ru, String en) { return isRu ? ru : en; }

    private String sha256(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest((raw.trim().toLowerCase(Locale.ROOT) + SALT).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { return ""; }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        isRu = Locale.getDefault().getLanguage().startsWith("ru") || Locale.getDefault().getLanguage().startsWith("be");

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                try {
                    tts.setLanguage(new Locale("ru", "RU"));
                    tts.setPitch(0.45f);
                    tts.setSpeechRate(0.78f);
                } catch (Exception ignored) {}
            }
        });

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0D0F14"));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(36, 40, 36, 40);
        scroll.addView(root);

        ImageView phantomBanner = new ImageView(this);
        int pRes = getResources().getIdentifier("phantom_logo", "drawable", getPackageName());
        if (pRes != 0) phantomBanner.setImageResource(pRes);
        phantomBanner.setLayoutParams(new LinearLayout.LayoutParams(-1, 180));
        phantomBanner.setPadding(0, 8, 0, 8);
        root.addView(phantomBanner);

        TextView title = new TextView(this);
        title.setText("ILLUSIONIST PRO v" + APP_VERSION);
        title.setTextColor(Color.parseColor("#39FF14"));
        title.setTextSize(24f);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Phantom Road Studio | Модуль «Ядовитое лезвие» + Театральная сцена");
        sub.setTextColor(Color.parseColor("#FFD166"));
        sub.setTextSize(12.5f);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 6, 0, 16);
        root.addView(sub);

        statusBanner = new TextView(this);
        statusBanner.setText(tr(
            "МОДУЛЬ «ЯДОВИТОЕ ЛЕЗВИЕ» АКТИВЕН\nПри атаке: ОШИБКА ВЗЛОМА + Театральная сцена",
            "POISON BLADE MODULE ACTIVE\nOn attack: HACK ERROR + Theatrical Finale"
        ));
        statusBanner.setTextColor(Color.parseColor("#06D6A0"));
        statusBanner.setBackgroundColor(Color.parseColor("#161B24"));
        statusBanner.setPadding(24, 20, 24, 20);
        statusBanner.setTextSize(13.5f);
        statusBanner.setTypeface(null, Typeface.BOLD);
        root.addView(statusBanner);

        emailInput = new EditText(this);
        emailInput.setHint(tr("Сейф хозяина (SHA-256 | 3 чужих попытки = ОШИБКА ВЗЛОМА)...", "Owner Vault (SHA-256 | 3 strikes = HACK ERROR)..."));
        emailInput.setHintTextColor(Color.parseColor("#6C757D"));
        emailInput.setTextColor(Color.WHITE);
        emailInput.setBackgroundColor(Color.parseColor("#1B202C"));
        emailInput.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailInput.setPadding(24, 22, 24, 22);
        LinearLayout.LayoutParams inpLp = new LinearLayout.LayoutParams(-1, -2);
        inpLp.setMargins(0, 16, 0, 10);
        emailInput.setLayoutParams(inpLp);
        root.addView(emailInput);

        makeBtn(root, tr("1. КОНТРОЛЬ ПОЧТЫ ХОЗЯИНА (SHA-256)", "1. OWNER EMAIL GUARD (SHA-256)"), "#7209B7", v -> verifyEmail());
        makeBtn(root, tr("2. СРЕЗ БУФЕРА («ЯДОВИТОЕ ЛЕЗВИЕ»)", "2. POISON BLADE CLIPBOARD CUT"), "#1E962D", v -> {
            poisonBladeCut();
            logView.setText(tr("[ЯДОВИТОЕ ЛЕЗВИЕ] Срез выполнен! В буфер записано: ОШИБКА ВЗЛОМА.", "[POISON BLADE] Cut executed -> HACK ERROR."));
        });
        makeBtn(root, tr("3. ТЕСТ: «ЯДОВИТОЕ ЛЕЗВИЕ» + СЦЕНА", "3. TEST: POISON BLADE + THEATRE"), "#E67E22", v -> showIllusionTrap("http://hacker-stealer.xyz"));
        makeBtn(root, tr("4. СДЕЛАТЬ БРАУЗЕРОМ ПО УМОЛЧАНИЮ", "4. SET AS DEFAULT BROWSER"), "#0077B6", v -> openDefaultApps());
        makeBtn(root, tr("5. РАДАР ОПАСНЫХ ПРАВ (ACCESSIBILITY)", "5. DANGEROUS PERMISSIONS RADAR"), "#E63946", v -> runRadar());
        makeBtn(root, tr("6. СНЕСТИ ДОМЕН ФИШЕРА (ABUSE-ЖАЛОБА)", "6. TAKEDOWN PHISHING DOMAIN (ABUSE)"), "#D90429", v -> generateAbuse());
        makeBtn(root, tr("7. ОБНОВИТЬ В 1 КЛИК (БЕЗ GBOX)", "7. 1-CLICK UPDATE (NO GBOX)"), "#2B2D42", v -> checkUpdates());

        logView = new TextView(this);
        logView.setTextColor(Color.parseColor("#EDF2F4"));
        logView.setBackgroundColor(Color.parseColor("#12161F"));
        logView.setPadding(24, 24, 24, 24);
        logView.setTextSize(13f);
        logView.setText(tr(
            "Иллюзионист PRO v2.3 на посту: модуль «Ядовитое лезвие» срезает атаки моментом -> ОШИБКА ВЗЛОМА + живая Театральная сцена со Смертью и голосом.",
            "Illusionist PRO v2.3 active: Poison Blade severs attacks -> HACK ERROR + Grim Reaper Finale."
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
        decoyWebView.setLayoutParams(new LinearLayout.LayoutParams(-1, 220));
        root.addView(decoyWebView);

        setContentView(scroll);
        checkIntent(getIntent());
    }

        @Override
    protected void onResume() {
        super.onResume();
        try {
            ClipboardManager cb = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cb != null && cb.hasPrimaryClip() && cb.getPrimaryClip().getItemCount() > 0) {
                CharSequence cs = cb.getPrimaryClip().getItemAt(0).getText();
                if (cs != null) {
                    String clip = cs.toString().toLowerCase(Locale.ROOT);
                    if (!clip.contains("ошибка взлома") && !clip.contains("poison blade")) {
                        boolean bad = clip.startsWith("http://");
                        for (String m : PHISHING_MARKERS) if (clip.contains(m)) bad = true;
                        if (bad) {
                            poisonBladeCut();
                            statusBanner.setText("АВТО-ЩИТ v2.4: УГРОЗА В БУФЕРЕ СРЕЗАНА -> ОШИБКА ВЗЛОМА!");
                            statusBanner.setTextColor(Color.parseColor("#39FF14"));
                            showIllusionTrap(cs.toString());
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); checkIntent(i); }

    @Override
    protected void onDestroy() {
        if (tts != null) { try { tts.stop(); tts.shutdown(); } catch (Exception ignored) {} }
        super.onDestroy();
    }

    private void poisonBladeCut() {
        try {
            String hex = Integer.toHexString(new Random().nextInt(0xFFFFFF)).toUpperCase(Locale.ROOT);
            ClipboardManager cb = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cb != null) cb.setPrimaryClip(ClipData.newPlainText("Illusionist", "ОШИБКА ВЗЛОМА // POISON BLADE: " + hex));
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
            boolean bad = false;
            for (String m : PHISHING_MARKERS) if (low.contains(m)) bad = true;
            if (bad) {
                lastBadDomain = (u.getHost() != null) ? u.getHost() : url;
                poisonBladeCut();
                statusBanner.setText(tr("ОШИБКА ВЗЛОМА! «ЯДОВИТОЕ ЛЕЗВИЕ» СРЕЗАЛО:\n", "HACK ERROR! POISON BLADE SEVERED:\n") + lastBadDomain);
                statusBanner.setTextColor(Color.parseColor("#39FF14"));
                logView.setText(tr("[ЯДОВИТОЕ ЛЕЗВИЕ] Атака срезана -> ОШИБКА ВЗЛОМА:\n", "[POISON BLADE] Attack severed -> HACK ERROR:\n") + url);
                illusion("about:blank");
                showIllusionTrap(url);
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
            logView.setText(tr("[ОШИБКА ВЗЛОМА] Форма заморожена на " + sec + " сек.", "[HACK ERROR] Form frozen for " + sec + " sec."));
            return;
        }
        String e = emailInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        if (!e.contains("@")) { logView.setText(tr("[EMAIL GUARD] Введите корректный e-mail.", "[EMAIL GUARD] Enter valid e-mail.")); return; }
        SharedPreferences p = getSharedPreferences("phantom_vault", MODE_PRIVATE);

        String legacy = p.getString("owner_email", null);
        if (legacy != null && p.getString("owner_hash", null) == null) {
            p.edit().putString("owner_hash", sha256(legacy)).remove("owner_email").apply();
        }

        String savedHash = p.getString("owner_hash", null);
        String inputHash = sha256(e);

        if (savedHash == null) {
            p.edit().putString("owner_hash", inputHash).apply();
            failAttempts = 0;
            emailInput.setText("");
            statusBanner.setText(tr("ЭТАЛОН ХОЗЯИНА ЗАШИФРОВАН (SHA-256)", "OWNER HASH LOCKED (SHA-256)"));
            statusBanner.setTextColor(Color.parseColor("#06D6A0"));
            logView.setText(tr("[OK] Почта хозяина захеширована в SHA-256.", "[OK] Owner email hashed with SHA-256."));
        } else if (savedHash.equals(inputHash)) {
            failAttempts = 0;
            statusBanner.setText(tr("ДОСТУП РАЗРЕШЁН: ХОЗЯИН ПОДТВЕРЖДЁН", "ACCESS GRANTED: OWNER VERIFIED"));
            statusBanner.setTextColor(Color.parseColor("#06D6A0"));
            logView.setText(tr("[OK] Криптографический отпечаток SHA-256 совпал!", "[OK] SHA-256 fingerprint matched!"));
        } else {
            failAttempts++;
            poisonBladeCut();
            emailInput.setText("ОШИБКА ВЗЛОМА");
            long delaySec = failAttempts * 5L;
            lockUntilMs = now + delaySec * 1000L;
            statusBanner.setText(tr(
                "ОШИБКА ВЗЛОМА («ЯДОВИТОЕ ЛЕЗВИЕ»)! ПОПЫТОК: " + failAttempts + " / 3",
                "HACK ERROR (POISON BLADE)! ATTEMPTS: " + failAttempts + " / 3"
            ));
            statusBanner.setTextColor(Color.parseColor("#39FF14"));
            logView.setText(tr(
                "[ОШИБКА ВЗЛОМА #" + failAttempts + "] Чужой адрес срезан! Пауза " + delaySec + "с.",
                "[HACK ERROR #" + failAttempts + "] Intruder severed! Tarpit " + delaySec + "s."
            ));
            illusion("about:blank");
            if (failAttempts >= 3) {
                failAttempts = 0;
                emailInput.setText("");
                showIllusionTrap(e);
            }
        }
    }

    private void showIllusionTrap(String payload) {
        poisonBladeCut();

        // Звуковой аккорд + живой низкий голос Смерти через встроенный TTS Android
        new Thread(() -> {
            try {
                ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 85);
                int[] notes = {ToneGenerator.TONE_DTMF_1, ToneGenerator.TONE_DTMF_1, ToneGenerator.TONE_DTMF_4, ToneGenerator.TONE_DTMF_1};
                for (int n : notes) { tg.startTone(n, 240); Thread.sleep(280); }
                tg.release();
            } catch (Exception ignored) {}
        }).start();

        try {
            if (tts != null) {
                tts.speak("Ошибка взлома! Привет! Я пришла за тобой, друг мой... твоё время вышло!", TextToSpeech.QUEUE_FLUSH, null, "REAPER_VERDICT");
            }
        } catch (Exception ignored) {}

        Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dlg.setCancelable(false);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.parseColor("#0D0A12"));
        cardBg.setStroke(4, Color.parseColor("#D90429"));
        cardBg.setCornerRadius(20);
        card.setBackground(cardBg);

        // Красный мигающий баннер: [ ОШИБКА ВЗЛОМА ]
        TextView errBanner = new TextView(this);
        errBanner.setText("[ ОШИБКА ВЗЛОМА ]");
        errBanner.setTextColor(Color.WHITE);
        errBanner.setBackgroundColor(Color.parseColor("#D90429"));
        errBanner.setTextSize(22f);
        errBanner.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        errBanner.setGravity(Gravity.CENTER);
        errBanner.setPadding(16, 18, 16, 18);
                card.addView(errBanner);
        ObjectAnimator blink = ObjectAnimator.ofFloat(errBanner, "alpha", 1.0f, 0.35f);
        blink.setDuration(420);
        blink.setRepeatCount(ValueAnimator.INFINITE);
        blink.setRepeatMode(ValueAnimator.REVERSE);
        blink.start();

        // Неоновая полоса модуля «Ядовитое лезвие»
        TextView bladeStrip = new TextView(this);
        bladeStrip.setText("МОДУЛЬ «ЯДОВИТОЕ ЛЕЗВИЕ»: АТАКА СРЕЗАНА МОМЕНТАЛЬНО");
        bladeStrip.setTextColor(Color.parseColor("#0D0A12"));
        bladeStrip.setBackgroundColor(Color.parseColor("#39FF14"));
        bladeStrip.setTextSize(11.5f);
        bladeStrip.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        bladeStrip.setGravity(Gravity.CENTER);
        bladeStrip.setPadding(10, 10, 10, 10);
        card.addView(bladeStrip);

        // Театральная сцена (картинка Смерти с косой + раздвижной алый занавес)
        FrameLayout stage = new FrameLayout(this);
        stage.setBackgroundColor(Color.BLACK);
        int stageH = (int)(getResources().getDisplayMetrics().heightPixels * 0.34f);
        stage.setLayoutParams(new LinearLayout.LayoutParams(-1, stageH));

        ImageView reaperView = new ImageView(this);
        int rRes = getResources().getIdentifier("reaper_art", "drawable", getPackageName());
        if (rRes != 0) reaperView.setImageResource(rRes);
        reaperView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        stage.addView(reaperView, new FrameLayout.LayoutParams(-1, -1));

        // Плавная анимация наезда и парения Смерти с косой
        ObjectAnimator animX = ObjectAnimator.ofFloat(reaperView, "scaleX", 1.02f, 1.13f);
        animX.setDuration(2600);
        animX.setRepeatCount(ValueAnimator.INFINITE);
        animX.setRepeatMode(ValueAnimator.REVERSE);
        animX.setInterpolator(new AccelerateDecelerateInterpolator());
        animX.start();

        ObjectAnimator animY = ObjectAnimator.ofFloat(reaperView, "scaleY", 1.02f, 1.13f);
        animY.setDuration(2600);
        animY.setRepeatCount(ValueAnimator.INFINITE);
        animY.setRepeatMode(ValueAnimator.REVERSE);
        animY.setInterpolator(new AccelerateDecelerateInterpolator());
        animY.start();

        // Алые шторы театрального занавеса слева и справа
        int halfW = (int)(getResources().getDisplayMetrics().widthPixels * 0.46f);
        View curtainL = new View(this);
        GradientDrawable cGradL = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{Color.parseColor("#870A1C"), Color.parseColor("#41050F")});
        curtainL.setBackground(cGradL);
        stage.addView(curtainL, new FrameLayout.LayoutParams(halfW, -1, Gravity.LEFT));

        View curtainR = new View(this);
        GradientDrawable cGradR = new GradientDrawable(GradientDrawable.Orientation.RIGHT_LEFT, new int[]{Color.parseColor("#870A1C"), Color.parseColor("#41050F")});
        curtainR.setBackground(cGradR);
        stage.addView(curtainR, new FrameLayout.LayoutParams(halfW, -1, Gravity.RIGHT));

        card.addView(stage);

        // Раздвигаем занавес через 250 мс после появления окна
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            curtainL.animate().translationX(-halfW * 0.88f).setDuration(1200).start();
            curtainR.animate().translationX(halfW * 0.88f).setDuration(1200).start();
        }, 250);

        // Коронная реплика Смерти + алые гвоздики
        TextView quoteTv = new TextView(this);
        quoteTv.setText("«Привет! Я пришла за тобой друг мой , твое время вышло.»\n( @ )   ОШИБКА ВЗЛОМА СИСТЕМЫ — АКТ ЗАКРЫТ   ( @ )");
        quoteTv.setTextColor(Color.parseColor("#FF4D6D"));
        quoteTv.setTextSize(14f);
        quoteTv.setTypeface(null, Typeface.BOLD);
        quoteTv.setGravity(Gravity.CENTER);
        quoteTv.setPadding(20, 20, 20, 20);
        card.addView(quoteTv);

        makeBtn(card, tr("ОПУСТИТЬ ЗАНАВЕС И ВЕРНУТЬСЯ В ПАНЕЛЬ", "LOWER CURTAIN & RETURN"), "#2B2D42", v -> {
            try { if (tts != null) tts.stop(); } catch (Exception ignored) {}
            dlg.dismiss();
        });

        dlg.setContentView(card);
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        dlg.show();
        if (dlg.getWindow() != null) {
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
            lp.copyFrom(dlg.getWindow().getAttributes());
            lp.width = (int)(getResources().getDisplayMetrics().widthPixels * 0.92f);
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            dlg.getWindow().setAttributes(lp);
        }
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

    // Прямое открытие штатного браузера Android в обход GBox!
    private void openUrlBypassGBox(String targetUrl) {
        String[] cleanBrowsers = {
            "com.huawei.browser", "com.hihonor.browser", "com.android.chrome",
            "com.yandex.browser", "org.mozilla.firefox", "com.sec.android.app.sbrowser", "com.android.browser"
        };
        PackageManager pm = getPackageManager();
        for (String pkg : cleanBrowsers) {
            try {
                pm.getPackageInfo(pkg, 0);
                Intent direct = new Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl));
                direct.setPackage(pkg);
                startActivity(direct);
                return;
            } catch (Exception ignored) {}
        }
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)));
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
                String apkUrl = DEFAULT_APK_URL;
                int uIdx = json.indexOf("\"android_url\"");
                if (uIdx >= 0) {
                    int u1 = json.indexOf("\"", json.indexOf(":", uIdx) + 1);
                    int u2 = json.indexOf("\"", u1 + 1);
                    if (u1 > 0 && u2 > u1) apkUrl = json.substring(u1 + 1, u2).trim();
                }
                final String fVer = remoteVer; final String fUrl = apkUrl;
                runOnUiThread(() -> showPhantomUpdateDialog(fVer, fUrl));
            } catch (Exception e) {
                runOnUiThread(() -> showPhantomUpdateDialog(APP_VERSION, DEFAULT_APK_URL));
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
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#11131A")); bg.setCornerRadius(24); bg.setStroke(3, Color.parseColor("#39FF14"));
        box.setBackground(bg);

        ImageView iv = new ImageView(this);
        int resId = getResources().getIdentifier("phantom_logo", "drawable", getPackageName());
        if (resId != 0) iv.setImageResource(resId);
        LinearLayout.LayoutParams lpIv = new LinearLayout.LayoutParams(120, 120);
        lpIv.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(iv, lpIv);

        TextView tv = new TextView(this);
        tv.setText(hasNew
            ? tr("Доступно обновление Illusionist PRO v" + remoteVer, "Update Available: Illusionist PRO v" + remoteVer)
            : tr("Установлена актуальная версия\nIllusionist PRO v" + APP_VERSION + " («Ядовитое лезвие»)", "Latest Version Installed\nIllusionist PRO v" + APP_VERSION + " (Poison Blade)"));
        tv.setTextColor(Color.parseColor("#39FF14")); tv.setTextSize(17); tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER); tv.setPadding(0, 16, 0, 20);
        box.addView(tv);

        if (hasNew) {
            makeBtn(box, tr("Обновить сейчас (без GBox)", "Update Now (Direct)"), "#1E962D", v -> {
                dlg.dismiss();
                openUrlBypassGBox(apkUrl);
            });
            makeBtn(box, tr("Отменить", "Cancel"), "#272A36", v -> dlg.dismiss());
        } else {
            makeBtn(box, tr("Отлично", "OK"), "#1E962D", v -> dlg.dismiss());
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

