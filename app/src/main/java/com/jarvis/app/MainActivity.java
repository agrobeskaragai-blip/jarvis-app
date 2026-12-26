package com.jarvis.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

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
        root.setBackgroundColor(Color.rgb(5, 15, 30));

        TextView title = new TextView(this);
        title.setText("Д.Ж.А.Р.В.И.С.");
        title.setTextColor(Color.rgb(80, 200, 255));
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 40, 0, 20);
        root.addView(title);

        scroll = new ScrollView(this);
        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        messages.setPadding(30, 10, 30, 10);
        scroll.addView(messages);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setPadding(20, 10, 20, 30);

        input = new EditText(this);
        input.setHint("Напишите сэру...");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.GRAY);
        bottom.addView(input, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button mic = new Button(this);
        mic.setText("🎤");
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
        send.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (!text.isEmpty()) {
                input.setText("");
                sendToJarvis(text);
            }
        });
        bottom.addView(send);

        root.addView(bottom);
        setContentView(root);

        addMessage("Джарвис: К вашим услугам, сэр.", false);
    }

    private void addMessage(String text, boolean mine) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(17);
        tv.setPadding(24, 16, 24, 16);
        tv.setTextColor(mine ? Color.WHITE : Color.rgb(180, 230, 255));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = mine ? Gravity.END : Gravity.START;
        lp.setMargins(0, 8, 0, 8);
        tv.setLayoutParams(lp);
        messages.addView(tv);
        scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN));
    }

    private void sendToJarvis(String text) {
        addMessage("Вы: " + text, true);
        addMessage("Джарвис думает...", false);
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
                thinking.setText("Джарвис: " + finalAnswer);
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
                sendToJarvis(results.get(0));
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}
