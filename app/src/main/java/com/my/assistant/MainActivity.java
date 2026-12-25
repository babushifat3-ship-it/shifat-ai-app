package com.my.assistant;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import android.widget.*;
import java.text.Normalizer;
import java.util.*;

public class MainActivity extends Activity {
    private TextToSpeech tts;
    private SpeechRecognizer ears;
    private TextView status;
    private EditText reply;
    private SharedPreferences prefs;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("cfg", MODE_PRIVATE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 40, 40, 40);
        status = new TextView(this);
        status.setTextSize(20);
        status.setText("বাটন চেপে বলুন");
        box.addView(status);
        button(box, "🎤 বলুন", this::listen);
        reply = new EditText(this);
        reply.setText(prefs.getString("reply", "আমি এখন ব্যস্ত আছি, পরে কথা বলছি।"));
        box.addView(reply);
        button(box, "অটো রিপ্লাই অনুমতি দিন",
            () -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        setContentView(box);

        tts = new TextToSpeech(this, s -> {
            if (s != TextToSpeech.SUCCESS) return;
            tts.setLanguage(new Locale("bn", "BD"));
            tts.setPitch(1.2f);
            tts.setSpeechRate(0.95f);
        });
        ears = SpeechRecognizer.createSpeechRecognizer(this);
        ears.setRecognitionListener(new RecognitionListener() {
            public void onResults(Bundle r) {
                ArrayList<String> l = r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (l != null && !l.isEmpty()) run(l.get(0));
            }
            public void onError(int e) { status.setText("বুঝতে পারিনি, আবার বলুন (" + e + ")"); }
            public void onReadyForSpeech(Bundle p) { status.setText("শুনছি..."); }
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float v) {}
            public void onBufferReceived(byte[] d) {}
            public void onEndOfSpeech() {}
            public void onPartialResults(Bundle p) {}
            public void onEvent(int t, Bundle p) {}
        });
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != 0)
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
    }

    private void button(LinearLayout box, String text, Runnable action) {
        Button x = new Button(this);
        x.setText(text);
        x.setOnClickListener(v -> action.run());
        box.addView(x);
    }

    private void listen() {
        tts.stop();
        ears.startListening(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD"));
    }

    private static String clean(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFC).toLowerCase().replace(" ", "");
    }

    private static boolean has(String text, String... words) {
        for (String w : words) if (text.contains(clean(w))) return true;
        return false;
    }

    private void say(String s) {
        status.setText(s);
        tts.speak(s, TextToSpeech.QUEUE_FLUSH, null, "a");
    }

    private void run(String heard) {
        String c = clean(heard);
        if (has(c, "রিপ্লাই", "reply")) {
            boolean on = !has(c, "বন্ধ", "off");
            prefs.edit().putBoolean("auto", on).putString("reply", reply.getText().toString()).apply();
            say(on ? "অটো রিপ্লাই চালু করলাম" : "অটো রিপ্লাই বন্ধ করলাম");
        } else if (has(c, "বের হ", "বের কর", "বেরিয়ে", "হোমে", "exit")) {
            startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            say("ঠিক আছে, বের হয়ে গেলাম");
        } else if (has(c, "ওপেন", "খোল", "খুলে", "চালু", "open")) {
            openApp(c);
        } else {
            say("এই কাজটা আমি এখনো শিখিনি");
        }
    }

    private void openApp(String c) {
        String[][] names = {{"ইউটিউব","youtube"},{"ফেসবুক","facebook"},{"হোয়াটসঅ্যাপ","whatsapp"},
            {"মেসেঞ্জার","messenger"},{"ক্যামেরা","camera"},{"ক্রোম","chrome"},{"গ্যালারি","gallery"},
            {"সেটিং","settings"},{"ইমো","imo"},{"টিকটক","tiktok"}};
        for (String[] n : names) c = c.replace(clean(n[0]), n[1]);
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        String best = "", pkg = null;
        for (ResolveInfo r : getPackageManager().queryIntentActivities(q, 0)) {
            String label = clean(r.loadLabel(getPackageManager()).toString());
            if (label.length() > best.length() && c.contains(label)) {
                best = label;
                pkg = r.activityInfo.packageName;
            }
        }
        if (pkg == null) { say("অ্যাপটি খুঁজে পাইনি"); return; }
        say("খুলছি");
        startActivity(getPackageManager().getLaunchIntentForPackage(pkg));
    }

    @Override protected void onPause() {
        super.onPause();
        prefs.edit().putString("reply", reply.getText().toString()).apply();
    }

    @Override protected void onDestroy() {
        ears.destroy();
        tts.shutdown();
        super.onDestroy();
    }
}
