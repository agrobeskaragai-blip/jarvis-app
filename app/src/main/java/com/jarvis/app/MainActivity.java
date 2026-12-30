package com.jarvis.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {

    private LinearLayout messages;
    private ScrollView scroll;
    private EditText input;
    private TextToSpeech tts;
    private TextView orb;
    private boolean torchOn = false;

    private GradientDrawable rounded(int color, int radius, int strokeColor, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        if (stroke > 0) d.setStroke(stroke, strokeColor);
        return d;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("ru", "RU"));
                tts.setPitch(0.85f);
                tts.setSpeechRate(0.95f);
            }
        });

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(2, 8, 20));
        root.setPadding(24, 30, 24, 20);

        orb = new TextView(this);
        orb.setText("◉");
        orb.setTextColor(Color.rgb(120, 220, 255));
        orb.setTextSize(54);
        orb.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Color.rgb(4, 35, 65));
        circle.setStroke(6, Color.rgb(0, 190, 255));
        orb.setBackground(circle);
        LinearLayout.LayoutParams orbLp = new LinearLayout.LayoutParams(230, 230);
        orbLp.gravity = Gravity.CENTER_HORIZONTAL;
        orbLp.setMargins(0, 10, 0, 10);
        root.addView(orb, orbLp);

        TextView title = new TextView(this);
        title.setText("Д.Ж.А.Р.В.И.С.");
        title.setTextColor(Color.rgb(120, 220, 255));
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView status = new TextView(this);
        status.setText("●  СИСТЕМА ОНЛАЙН");
        status.setTextColor(Color.rgb(80, 255, 170));
        status.setTextSize(12);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 4, 0, 14);
        root.addView(status);

        scroll = new ScrollView(this);
        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        messages.setPadding(6, 10, 6, 10);
        scroll.addView(messages);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(0, 12, 0, 6);

        input = new EditText(this);
        input.setHint("Приказ, сэр...");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.rgb(130, 170, 200));
        input.setPadding(30, 22, 30, 22);
        input.setBackground(rounded(Color.rgb(8, 30, 55), 60, Color.rgb(0, 150, 220), 3));
        LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        inputLp.setMargins(0, 0, 12, 0);
        bottom.addView(input, inputLp);

        Button mic = new Button(this);
        mic.setText("🎤");
        mic.setBackground(rounded(Color.rgb(8, 30, 55), 60, Color.rgb(0, 150, 220), 3));
        mic.setOnClickListener(v -> {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU");
            startActivityForResult(intent, 1);
        });
        bottom.addView(mic);

        Button send = new Button(this);
        send.setText("➤");
        send.setTextColor(Color.WHITE);
        send.setBackground(rounded(Color.rgb(0, 130, 220), 60, Color.rgb(120, 220, 255), 3));
        send.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (!text.isEmpty()) {
                input.setText("");
                handleCommand(text);
            }
        });
        LinearLayout.LayoutParams sendLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        sendLp.setMargins(12, 0, 0, 0);
        bottom.addView(send, sendLp);

        root.addView(bottom);
        setContentView(root);

        addMessage("К вашим услугам, сэр. Скажите: открой YouTube", false);
    }

    private void addMessage(String text, boolean mine) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(17);
        tv.setPadding(28, 18, 28, 18);
        tv.setTextColor(Color.WHITE);
        tv.setBackground(mine
                ? rounded(Color.rgb(0, 110, 200), 42, 0, 0)
                : rounded(Color.rgb(10, 38, 68), 42, Color.rgb(0, 140, 210), 2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = mine ? Gravity.END : Gravity.START;
        lp.setMargins(0, 8, 0, 8);
        tv.setLayoutParams(lp);
        messages.addView(tv);
        scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN));
    }

    private void jarvisSay(String text) {
        addMessage(text, false);
        if (tts != null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis");
    }

    private boolean openPackage(String pkg, String name) {
        Intent intent = getPackageManager().getLaunchIntentForPackage(pkg);
        if (intent != null) {
            startActivity(intent);
            jarvisSay("Открываю " + name + ", сэр.");
            return true;
        }
        jarvisSay("Сэр, " + name + " на телефоне не нашёл.");
        return true;
    }

    private boolean tryOpenApp(String raw) {
        String q = raw.toLowerCase(new Locale("ru", "RU"));
        if (!q.contains("откро") && !q.contains("включ") && !q.contains("запуст")) return false;

        if (q.contains("ютуб") || q.contains("youtube")) return openPackage("com.google.android.youtube", "YouTube");
        if (q.contains("ватсап") || q.contains("whatsapp")) return openPackage("com.whatsapp", "WhatsApp");
        if (q.contains("телеграм") || q.contains("telegram")) return openPackage("org.telegram.messenger", "Telegram");
        if (q.contains("хром") || q.contains("chrome")) return openPackage("com.android.chrome", "Chrome");
        if (q.contains("роблокс") || q.contains("roblox")) return openPackage("com.roblox.client", "Roblox");
        if (q.contains("калькулятор")) return openPackage("com.google.android.calculator", "калькулятор");
        if (q.contains("карт")) return openPackage("com.google.android.apps.maps", "карты");

        try {
            if (q.contains("камер")) {
                startActivity(new Intent(MediaStore.ACTION_IMAGE_CAPTURE));
                jarvisSay("Открываю камеру, сэр.");
                return true;
            }
            if (q.contains("фото") || q.contains("галере")) {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setType("image/*");
                startActivity(intent);
                jarvisSay("Открываю фото, сэр.");
                return true;
            }
            if (q.contains("настройк")) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
                jarvisSay("Открываю настройки, сэр.");
                return true;
            }
            if (q.contains("фонарик")) {
                CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
                String id = cm.getCameraIdList()[0];
                torchOn = !torchOn;
                cm.setTorchMode(id, torchOn);
                jarvisSay(torchOn ? "Фонарик включён, сэр." : "Фонарик выключен, сэр.");
                return true;
            }
        } catch (Exception e) {
            jarvisSay("Сэр, не получилось открыть.");
            return true;
        }
        return false;
    }

    private void handleCommand(String text) {
        addMessage(text, true);
        if (tryOpenApp(text)) return;
        sendToJarvis(text);
    }

    private void sendToJarvis(String text) {
        addMessage("Думаю...", false);
        final TextView thinking = (TextView) messages.getChildAt(messages.getChildCount() - 1);

        new Thread(() -> {
            String answer;
            try {
                URL url = new URL("https://jarvis-bot-s7j6.onrender.com/chat");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                conn.setConnectTimeout(60000);
                conn.setReadTimeout(120000);
                conn.setDoOutput(true);
                JSONObject body = new JSONObject();
                body.put("text", text);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                }
                answer = new JSONObject(sb.toString()).optString("answer", "Сэр, пустой ответ.");
            } catch (Exception e) {
                answer = "Сэр, связь с сервером потеряна. Проверьте интернет и попробуйте ещё раз.";
            }
            final String finalAnswer = answer;
            runOnUiThread(() -> {
                thinking.setText(finalAnswer);
                scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN));
                if (tts != null) {
                    tts.speak(finalAnswer, TextToSpeech.QUEUE_FLUSH, null, "jarvis");
                }
            });
        }).start();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1 && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results =
                    data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                handleCommand(results.get(0));
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}
