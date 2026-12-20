package com.igor.jarvis;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.BatteryManager;
import android.media.MediaPlayer;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.Vibrator;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final String PREFS = "jarvis";
    private static final String KEY_FISH = "fish_key";
    private static final String KEY_VOICE_MODE = "voice_mode";
    private static final String MODE_AUDIO = "audio";
    private static final String MODE_JARVIS_STYLE = "jarvis_style";
    private static final String MODE_JARVIS_SAMPLE = "jarvis_sample";
    private static final String JARVIS_SAMPLE_ASSET = "voz-jarvis.mp3";
    // The sample Igor sent is 1.7s ("Eu sou Jarvis."); the bundled reference
    // repeats it with short pauses to reach Fish Audio's ~10s minimum.
    private static final String JARVIS_SAMPLE_TEXT =
            "Eu sou Jarvis. Eu sou Jarvis. Eu sou Jarvis. Eu sou Jarvis. "
                    + "Eu sou Jarvis. Eu sou Jarvis. Eu sou Jarvis.";
    // Generic "Refined British Butler" voice from the Fish Audio library:
    // calm, formal British butler style, not a clone of the film actor.
    private static final String JARVIS_STYLE_REFERENCE_ID = "b3fd095e57a74d5e95e6a261faa40337";
    private static final String KEY_REMINDERS = "reminders";
    private static final String KEY_COMBAT = "combat_mode";
    private static final String KEY_XMAS = "christmas_mode";
    private static final String KEY_XMAS_MUSIC_NAME = "christmas_music_name";
    private static final String XMAS_MUSIC_FILE = "musica-natal.mp3";
    // Playlist de Natal (v2.6): várias músicas salvas, separada do "iniciar".
    private static final String KEY_XMAS_PLAYLIST_NAMES = "christmas_playlist_names";
    private static final String KEY_XMAS_PLAYLIST_INDEX = "christmas_playlist_index";
    private static final String XMAS_PLAYLIST_DIR = "natal-playlist";
    private static final int REQ_PICK_XMAS_MUSIC = 44;
    // Imagem flutuante (v2.7): escolhida no aparelho, salva só dentro do app.
    private static final int REQ_PICK_FLOAT_IMAGE = 45;
    private static final int REQ_SWAP_START_MUSIC = 46;
    private static final String FLOAT_IMAGE_FILE = "imagem-flutuante.jpg";
    private static final String KEY_FLOAT_IMAGE_NAME = "float_image_name";
    private static final String KEY_START_MUSIC_NAME = "start_music_name";
    private static final String REFERENCE_ASSET = "voz-referencia.mp3";
    private static final String REFERENCE_TEXT =
            "Medicina é a ciência que estuda o corpo humano, as doenças, a prevenção, "
                    + "o diagnóstico e os tratamentos para cuidar da saúde das pessoas.";
    private static final Locale PT_BR = new Locale("pt", "BR");

    private static final int BG = Color.rgb(2, 11, 24);
    private static final int PANEL = Color.rgb(6, 32, 58);
    private static final int CYAN = Color.rgb(53, 224, 255);
    private static final int TEXT = Color.rgb(223, 246, 255);
    private static final int MUTED = Color.rgb(127, 184, 204);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private ReactorView reactor;
    private TextView statusView;
    private TextView clockView;
    private TextView logView;
    private ScrollView logScroll;
    private EditText inputView;
    private EditText keyView;
    private TextView voiceStatusView;
    private Button audioVoiceButton;
    private Button jarvisVoiceButton;
    private Button sampleVoiceButton;
    private TextView remindersView;
    private TextView titleView;
    private TextView subtitleView;
    private TextView armorView;
    private Button combatButton;
    private Button christmasButton;
    private Button instagramButton;
    private TextView christmasMusicView;
    private TextView floatImageViewLabel;
    private ImageView floatBubbleView;
    private ImageView floatFullView;
    private FrameLayout floatOverlay;
    private Bitmap floatBitmap;
    private String christmasNowPlaying = null;
    private SnowView snowView;
    private ScrollView rootScrollView;
    private boolean combatMode = false;
    private boolean christmasMode = true;
    private AudioTrack christmasTrack;
    private final java.util.concurrent.atomic.AtomicInteger bellsSeq =
            new java.util.concurrent.atomic.AtomicInteger(0);
    private final List<Button> allButtons = new ArrayList<Button>();

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private SpeechRecognizer recognizer;
    private boolean listening = false;
    private MediaPlayer player;
    private boolean playMusicAfterPick = false;
    private boolean pendingMusicSearch = false;
    private byte[] referenceAudio;
    private byte[] jarvisSampleAudio;
    private final java.util.concurrent.atomic.AtomicInteger speakSeq =
            new java.util.concurrent.atomic.AtomicInteger(0);

    private boolean stopwatchRunning = false;
    private long stopwatchStart = 0;
    private long stopwatchAccumulated = 0;
    private Runnable timerRunnable;

    private final Runnable clockRunnable = new Runnable() {
        @Override
        public void run() {
            updateClock();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        combatMode = prefs.getBoolean(KEY_COMBAT, false);
        christmasMode = prefs.getBoolean(KEY_XMAS, true);
        migrateChristmasPlaylist();
        buildUi();
        initTts();
        requestPermissionsIfNeeded();
        handler.post(clockRunnable);
        refreshVoiceStatus();
        refreshRemindersView();
        setCombatMode(combatMode, false);
        setChristmasMode(christmasMode, false);
        bootSystems(false);
        logJarvis(christmasMode
                ? "Feliz Natal, senhor Igor! 🎄 Jarvis em edição de Natal online. "
                        + "Toque no reator e fale, ou toque em Música de Natal."
                : "Jarvis online, senhor. Toque no reator e fale, ou digite um comando.");
        setStatus("Pronto. Toque no reator para falar.");
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(clockRunnable);
        if (timerRunnable != null) handler.removeCallbacks(timerRunnable);
        stopPlayer();
        if (recognizer != null) {
            recognizer.destroy();
            recognizer = null;
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        super.onDestroy();
    }

    // ------------------------------------------------------------------ UI

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /** Liquid Glass: translucent layered gradient with a specular top edge. */
    private Drawable glassBg(boolean pressed) {
        GradientDrawable base = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                combatMode
                        ? new int[]{
                                Color.argb(pressed ? 115 : 80, 255, 210, 140),
                                Color.argb(pressed ? 80 : 50, 255, 90, 40),
                                Color.argb(pressed ? 95 : 65, 180, 25, 25)}
                        : christmasMode
                        ? new int[]{
                                Color.argb(pressed ? 115 : 82, 255, 225, 150),
                                Color.argb(pressed ? 85 : 55, 40, 175, 95),
                                Color.argb(pressed ? 95 : 68, 175, 30, 35)}
                        : new int[]{
                                Color.argb(pressed ? 105 : 72, 190, 240, 255),
                                Color.argb(pressed ? 70 : 42, 90, 180, 255),
                                Color.argb(pressed ? 88 : 58, 40, 110, 220)});
        base.setCornerRadius(dp(22));
        base.setStroke(dp(1), combatMode
                ? Color.argb(pressed ? 230 : 170, 255, 190, 90)
                : christmasMode
                ? Color.argb(pressed ? 235 : 180, 255, 210, 110)
                : Color.argb(pressed ? 220 : 150, 200, 245, 255));

        GradientDrawable shine = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.argb(120, 255, 255, 255), Color.argb(0, 255, 255, 255)});
        shine.setCornerRadius(dp(22));

        LayerDrawable layers = new LayerDrawable(new Drawable[]{base, shine});
        layers.setLayerInset(1, dp(2), dp(2), dp(2), dp(26));
        return layers;
    }

    private Drawable panelBg(int fill, int stroke) {
        return glassBg(false);
    }

    /** Degradê nas cores do Instagram (roxo, rosa, laranja) no estilo vidro do HUD. */
    private Drawable instagramBg(boolean pressed) {
        GradientDrawable base = new GradientDrawable(
                GradientDrawable.Orientation.BL_TR,
                new int[]{
                        Color.argb(pressed ? 235 : 205, 64, 93, 230),
                        Color.argb(pressed ? 235 : 205, 131, 58, 180),
                        Color.argb(pressed ? 235 : 205, 225, 48, 108),
                        Color.argb(pressed ? 235 : 205, 253, 29, 29),
                        Color.argb(pressed ? 235 : 205, 252, 176, 69)});
        base.setCornerRadius(dp(22));
        base.setStroke(dp(1), Color.argb(pressed ? 240 : 190, 255, 255, 255));
        GradientDrawable shine = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.argb(110, 255, 255, 255), Color.argb(0, 255, 255, 255)});
        shine.setCornerRadius(dp(22));
        LayerDrawable layers = new LayerDrawable(new Drawable[]{base, shine});
        layers.setLayerInset(1, dp(2), dp(2), dp(2), dp(26));
        return layers;
    }

    private void applyInstagramButtonBg() {
        if (instagramButton == null) return;
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, instagramBg(true));
        states.addState(new int[]{}, instagramBg(false));
        instagramButton.setBackground(states);
    }

    /** Deep-space background with soft colored glows behind the glass. */
    private Drawable liquidBackground() {
        return new Drawable() {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            public void draw(Canvas canvas) {
                android.graphics.Rect b = getBounds();
                paint.setShader(new android.graphics.LinearGradient(
                        0, 0, 0, b.height(),
                        combatMode ? Color.rgb(38, 8, 8)
                                : christmasMode ? Color.rgb(6, 34, 22) : Color.rgb(4, 16, 38),
                        combatMode ? Color.rgb(18, 4, 6)
                                : christmasMode ? Color.rgb(16, 6, 10) : Color.rgb(2, 8, 22),
                        Shader.TileMode.CLAMP));
                canvas.drawRect(b, paint);
                float[][] blobs = combatMode
                        ? new float[][]{
                                {0.18f, 0.16f, 0.55f, 255, 80, 30},
                                {0.88f, 0.34f, 0.48f, 255, 170, 40},
                                {0.25f, 0.78f, 0.52f, 200, 30, 30},
                                {0.85f, 0.92f, 0.45f, 255, 120, 40}}
                        : christmasMode
                        ? new float[][]{
                                {0.18f, 0.16f, 0.55f, 30, 190, 100},
                                {0.88f, 0.34f, 0.48f, 230, 45, 55},
                                {0.25f, 0.78f, 0.52f, 255, 190, 60},
                                {0.85f, 0.92f, 0.45f, 30, 150, 80}}
                        : new float[][]{
                                {0.18f, 0.16f, 0.55f, 0, 150, 255},
                                {0.88f, 0.34f, 0.48f, 120, 60, 255},
                                {0.25f, 0.78f, 0.52f, 0, 220, 220},
                                {0.85f, 0.92f, 0.45f, 40, 90, 255}};
                for (float[] blob : blobs) {
                    float cx = b.width() * blob[0];
                    float cy = b.height() * blob[1];
                    float r = b.width() * blob[2];
                    paint.setShader(new RadialGradient(cx, cy, r,
                            Color.argb(105, (int) blob[3], (int) blob[4], (int) blob[5]),
                            Color.argb(0, (int) blob[3], (int) blob[4], (int) blob[5]),
                            Shader.TileMode.CLAMP));
                    canvas.drawCircle(cx, cy, r, paint);
                }
                paint.setShader(null);
            }

            @Override
            public void setAlpha(int alpha) {
            }

            @Override
            public void setColorFilter(android.graphics.ColorFilter colorFilter) {
            }

            @Override
            public int getOpacity() {
                return android.graphics.PixelFormat.OPAQUE;
            }
        };
    }

    private TextView label(String text, float size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    private Button makeButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(TEXT);
        b.setTextSize(14);
        b.setAllCaps(false);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, glassBg(true));
        states.addState(new int[]{}, glassBg(false));
        b.setBackground(states);
        b.setElevation(dp(6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(46));
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        b.setLayoutParams(lp);
        b.setPadding(dp(14), 0, dp(14), 0);
        allButtons.add(b);
        return b;
    }

    private void buildUi() {
        ScrollView rootScroll = new ScrollView(this);
        rootScrollView = rootScroll;
        rootScroll.setBackground(liquidBackground());
        rootScroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(18), dp(16), dp(24));
        rootScroll.addView(root);

        TextView title = label("IGOR JARVIS", 30, CYAN, true);
        titleView = title;
        title.setGravity(Gravity.CENTER);
        title.setLetterSpacing(0.08f);
        root.addView(title);

        TextView subtitle = label("Assistente de voz do Igor • Armadura Mark VII", 14, MUTED, false);
        subtitleView = subtitle;
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle);

        clockView = label("", 16, TEXT, true);
        clockView.setGravity(Gravity.CENTER);
        clockView.setPadding(0, dp(8), 0, 0);
        root.addView(clockView);

        reactor = new ReactorView(this);
        LinearLayout.LayoutParams reactorLp = new LinearLayout.LayoutParams(dp(240), dp(240));
        reactorLp.gravity = Gravity.CENTER_HORIZONTAL;
        reactorLp.setMargins(0, dp(10), 0, dp(4));
        reactor.setLayoutParams(reactorLp);
        reactor.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleListening();
            }
        });
        root.addView(reactor);

        statusView = label("", 14, MUTED, false);
        statusView.setGravity(Gravity.CENTER);
        root.addView(statusView);

        LinearLayout musicRow = new LinearLayout(this);
        musicRow.setOrientation(LinearLayout.HORIZONTAL);
        Button pickMusicButton = makeButton("🎵 Escolher música");
        pickMusicButton.setTextSize(17);
        pickMusicButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                playMusicAfterPick = true;
                pickMusicFile();
            }
        });
        LinearLayout.LayoutParams pickLp = new LinearLayout.LayoutParams(
                0, dp(58), 1.4f);
        pickLp.setMargins(dp(4), dp(10), dp(4), dp(4));
        pickMusicButton.setLayoutParams(pickLp);
        musicRow.addView(pickMusicButton);
        Button startMusicButton = makeButton("▶ Iniciar");
        startMusicButton.setTextSize(17);
        startMusicButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleCommand("iniciar");
            }
        });
        LinearLayout.LayoutParams startLp = new LinearLayout.LayoutParams(
                0, dp(58), 1f);
        startLp.setMargins(dp(4), dp(10), dp(4), dp(4));
        startMusicButton.setLayoutParams(startLp);
        musicRow.addView(startMusicButton);
        root.addView(musicRow);

        // Imagem flutuante + trocar a música do "iniciar" (v2.7)
        LinearLayout floatRow = new LinearLayout(this);
        floatRow.setOrientation(LinearLayout.HORIZONTAL);
        Button pickFloatButton = makeButton("🖼 Escolher imagem flutuante");
        pickFloatButton.setTextSize(15);
        pickFloatButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickFloatImage();
            }
        });
        LinearLayout.LayoutParams pickFloatLp = new LinearLayout.LayoutParams(
                0, dp(58), 1.3f);
        pickFloatLp.setMargins(dp(4), dp(6), dp(4), dp(2));
        pickFloatButton.setLayoutParams(pickFloatLp);
        floatRow.addView(pickFloatButton);
        Button swapMusicButton = makeButton("🔁 Trocar música do iniciar");
        swapMusicButton.setTextSize(15);
        swapMusicButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickSwapStartMusic();
            }
        });
        LinearLayout.LayoutParams swapLp = new LinearLayout.LayoutParams(
                0, dp(58), 1.3f);
        swapLp.setMargins(dp(4), dp(6), dp(4), dp(2));
        swapMusicButton.setLayoutParams(swapLp);
        floatRow.addView(swapMusicButton);
        root.addView(floatRow);
        floatImageViewLabel = label("", 14, MUTED, false);
        floatImageViewLabel.setGravity(Gravity.CENTER);
        floatImageViewLabel.setPadding(dp(8), dp(2), dp(8), dp(4));
        root.addView(floatImageViewLabel);
        refreshFloatImageLabel();

        // Instagram: botão grande + atalhos de Reels e Direct (v2.8)
        LinearLayout instagramRow = new LinearLayout(this);
        instagramRow.setOrientation(LinearLayout.HORIZONTAL);
        instagramButton = makeButton("📸 Instagram");
        instagramButton.setTextSize(17);
        instagramButton.setTextColor(Color.WHITE);
        instagramButton.setTypeface(Typeface.DEFAULT_BOLD);
        instagramButton.setContentDescription("Abrir o Instagram");
        applyInstagramButtonBg();
        instagramButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openInstagram();
            }
        });
        LinearLayout.LayoutParams instagramLp = new LinearLayout.LayoutParams(
                0, dp(58), 1.3f);
        instagramLp.setMargins(dp(4), dp(6), dp(4), dp(2));
        instagramButton.setLayoutParams(instagramLp);
        instagramRow.addView(instagramButton);
        Button reelsButton = makeButton("🎬 Reels");
        reelsButton.setTextSize(16);
        reelsButton.setContentDescription("Abrir os Reels do Instagram");
        reelsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openInstagramReels();
            }
        });
        LinearLayout.LayoutParams reelsLp = new LinearLayout.LayoutParams(
                0, dp(58), 1f);
        reelsLp.setMargins(dp(4), dp(6), dp(4), dp(2));
        reelsButton.setLayoutParams(reelsLp);
        instagramRow.addView(reelsButton);
        Button directButton = makeButton("💬 Direct");
        directButton.setTextSize(16);
        directButton.setContentDescription("Abrir as mensagens do Instagram");
        directButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openInstagramDirect();
            }
        });
        LinearLayout.LayoutParams directLp = new LinearLayout.LayoutParams(
                0, dp(58), 1f);
        directLp.setMargins(dp(4), dp(6), dp(4), dp(2));
        directButton.setLayoutParams(directLp);
        instagramRow.addView(directButton);
        root.addView(instagramRow);

        // Armadura Mark VII: botões grandes e painel de diagnóstico
        LinearLayout armorRow = new LinearLayout(this);
        armorRow.setOrientation(LinearLayout.HORIZONTAL);
        Button armorButton = makeButton("🛡 Status da armadura");
        armorButton.setTextSize(16);
        armorButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleCommand("status da armadura");
            }
        });
        LinearLayout.LayoutParams armorLp = new LinearLayout.LayoutParams(0, dp(58), 1.3f);
        armorLp.setMargins(dp(4), dp(6), dp(4), dp(4));
        armorButton.setLayoutParams(armorLp);
        armorRow.addView(armorButton);
        combatButton = makeButton(combatMode ? "🔵 Modo normal" : "🔴 Modo combate");
        combatButton.setTextSize(16);
        combatButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleCommand(combatMode ? "modo normal" : "modo combate");
            }
        });
        LinearLayout.LayoutParams combatLp = new LinearLayout.LayoutParams(0, dp(58), 1f);
        combatLp.setMargins(dp(4), dp(6), dp(4), dp(4));
        combatButton.setLayoutParams(combatLp);
        armorRow.addView(combatButton);
        root.addView(armorRow);

        // Edição de Natal: botões grandes
        LinearLayout christmasRow = new LinearLayout(this);
        christmasRow.setOrientation(LinearLayout.HORIZONTAL);
        christmasButton = makeButton(christmasMode ? "🎄 Modo Natal: ligado" : "🎄 Modo Natal");
        christmasButton.setTextSize(16);
        christmasButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setChristmasMode(!christmasMode, true);
            }
        });
        LinearLayout.LayoutParams xmasLp = new LinearLayout.LayoutParams(0, dp(58), 1.2f);
        xmasLp.setMargins(dp(4), dp(6), dp(4), dp(4));
        christmasButton.setLayoutParams(xmasLp);
        christmasRow.addView(christmasButton);
        Button bellsButton = makeButton("🔔 Música de Natal");
        bellsButton.setTextSize(16);
        bellsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleCommand("música de natal");
            }
        });
        LinearLayout.LayoutParams bellsLp = new LinearLayout.LayoutParams(0, dp(58), 1f);
        bellsLp.setMargins(dp(4), dp(6), dp(4), dp(4));
        bellsButton.setLayoutParams(bellsLp);
        christmasRow.addView(bellsButton);
        root.addView(christmasRow);

        // Playlist de Natal do Igor (ex.: Jingle Bell Rock + Natal Todo Dia):
        // escolhidas no aparelho e salvas dentro do Jarvis, separadas da
        // playlist normal do comando "iniciar".
        LinearLayout pickXmasRow = new LinearLayout(this);
        pickXmasRow.setOrientation(LinearLayout.HORIZONTAL);
        Button pickChristmasMusicButton = makeButton("🎅 Escolher músicas de Natal");
        pickChristmasMusicButton.setTextSize(16);
        pickChristmasMusicButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickChristmasMusicFile();
            }
        });
        LinearLayout.LayoutParams pickXmasLp = new LinearLayout.LayoutParams(
                0, dp(58), 1.6f);
        pickXmasLp.setMargins(dp(4), dp(6), dp(4), dp(2));
        pickChristmasMusicButton.setLayoutParams(pickXmasLp);
        pickXmasRow.addView(pickChristmasMusicButton);
        Button nextChristmasButton = makeButton("⏭ Natal");
        nextChristmasButton.setTextSize(16);
        nextChristmasButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleCommand("próxima música de natal");
            }
        });
        LinearLayout.LayoutParams nextXmasLp = new LinearLayout.LayoutParams(
                0, dp(58), 1f);
        nextXmasLp.setMargins(dp(4), dp(6), dp(4), dp(2));
        nextChristmasButton.setLayoutParams(nextXmasLp);
        pickXmasRow.addView(nextChristmasButton);
        root.addView(pickXmasRow);
        christmasMusicView = label("", 14, MUTED, false);
        christmasMusicView.setGravity(Gravity.CENTER);
        christmasMusicView.setPadding(dp(8), dp(2), dp(8), dp(4));
        root.addView(christmasMusicView);
        refreshChristmasMusicLabel();

        armorView = label("", 14, TEXT, false);
        armorView.setPadding(dp(14), dp(10), dp(14), dp(10));
        armorView.setLineSpacing(dp(3), 1.15f);
        armorView.setBackground(panelBg(Color.rgb(3, 20, 38), Color.argb(140, 53, 224, 255)));
        LinearLayout.LayoutParams armorViewLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        armorViewLp.setMargins(dp(4), dp(4), dp(4), dp(4));
        armorView.setLayoutParams(armorViewLp);
        root.addView(armorView);

        // Quick command chips
        HorizontalScrollView chipsScroll = new HorizontalScrollView(this);
        chipsScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        String[] chipTexts = {
                "Status da armadura", "Modo combate", "Modo normal", "Iniciar sistemas",
                "🎄 Modo Natal", "🔔 Música de Natal", "🎅 Escolher músicas de Natal", "⏭ Próxima música de Natal", "🔔 Tocar sinos",
                "Feliz Natal", "Quantos dias para o Natal?",
                "Que horas são?", "Que dia é hoje?", "Testar voz",
                "Iniciar música", "🖼 Mostrar imagem", "Fechar imagem", "🔁 Trocar música do iniciar", "Próxima música", "Escolher música", "Parar música", "Ouvir áudio original", "Abrir o YouTube", "📸 Instagram", "🎬 Abrir Reels", "💬 Abrir Direct", "Conta uma piada",
                "Meus lembretes", "Ajuda"
        };
        for (final String chip : chipTexts) {
            Button b = makeButton(chip);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    handleCommand(chip);
                }
            });
            chips.addView(b);
        }
        chipsScroll.addView(chips);
        root.addView(chipsScroll);

        // Conversation log
        logView = label("", 15, TEXT, false);
        logView.setPadding(dp(12), dp(10), dp(12), dp(10));
        logView.setLineSpacing(dp(3), 1.1f);
        logScroll = new ScrollView(this);
        logScroll.setBackground(panelBg(Color.rgb(3, 20, 38), Color.argb(140, 53, 224, 255)));
        LinearLayout.LayoutParams logLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(250));
        logLp.setMargins(0, dp(8), 0, dp(8));
        logScroll.setLayoutParams(logLp);
        logScroll.addView(logView);
        root.addView(logScroll);

        // Input row
        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);

        inputView = new EditText(this);
        inputView.setHint("Digite um comando ou pergunta…");
        inputView.setHintTextColor(MUTED);
        inputView.setTextColor(TEXT);
        inputView.setTextSize(16);
        inputView.setBackground(panelBg(PANEL, Color.argb(160, 53, 224, 255)));
        inputView.setPadding(dp(14), dp(10), dp(14), dp(10));
        inputView.setSingleLine(true);
        LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(
                0, dp(52), 1f);
        inputLp.setMargins(dp(4), dp(4), dp(4), dp(4));
        inputView.setLayoutParams(inputLp);
        inputRow.addView(inputView);

        Button micButton = makeButton("🎙");
        micButton.setContentDescription("Falar com o Jarvis");
        micButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleListening();
            }
        });
        inputRow.addView(micButton);

        Button sendButton = makeButton("Enviar");
        sendButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String text = inputView.getText().toString().trim();
                if (!text.isEmpty()) {
                    inputView.setText("");
                    handleCommand(text);
                }
            }
        });
        inputRow.addView(sendButton);
        root.addView(inputRow);

        // Voice configuration
        TextView voiceTitle = label("Vozes do Jarvis", 19, CYAN, true);
        voiceTitle.setPadding(0, dp(18), 0, dp(4));
        root.addView(voiceTitle);

        LinearLayout voiceModeRow = new LinearLayout(this);
        voiceModeRow.setOrientation(LinearLayout.HORIZONTAL);
        audioVoiceButton = makeButton("Voz do seu áudio");
        audioVoiceButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setVoiceMode(MODE_AUDIO, true);
            }
        });
        voiceModeRow.addView(audioVoiceButton);
        jarvisVoiceButton = makeButton("Voz estilo Jarvis do filme");
        jarvisVoiceButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setVoiceMode(MODE_JARVIS_STYLE, true);
            }
        });
        voiceModeRow.addView(jarvisVoiceButton);
        root.addView(voiceModeRow);

        LinearLayout voiceModeRow2 = new LinearLayout(this);
        voiceModeRow2.setOrientation(LinearLayout.HORIZONTAL);
        sampleVoiceButton = makeButton("Voz \u201CEu sou Jarvis\u201D");
        sampleVoiceButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setVoiceMode(MODE_JARVIS_SAMPLE, true);
            }
        });
        voiceModeRow2.addView(sampleVoiceButton);
        root.addView(voiceModeRow2);

        voiceStatusView = label("", 14, MUTED, false);
        root.addView(voiceStatusView);

        TextView voiceHelp = label(
                "A voz estilo Jarvis do filme é um mordomo britânico calmo e formal, "
                        + "parecida com a do filme, sem ser a voz clonada do ator. "
                        + "Para as duas vozes com qualidade, cole aqui a sua chave "
                        + "grátis do Fish Audio (a mesma que você usa no Jarvis do Muse). "
                        + "Ela fica guardada só neste celular. Nunca mande a chave pelo chat.",
                13, MUTED, false);
        voiceHelp.setPadding(0, dp(4), 0, dp(6));
        root.addView(voiceHelp);

        keyView = new EditText(this);
        keyView.setHint("Cole a chave do Fish Audio aqui");
        keyView.setHintTextColor(MUTED);
        keyView.setTextColor(TEXT);
        keyView.setTextSize(15);
        keyView.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        keyView.setBackground(panelBg(PANEL, Color.argb(160, 53, 224, 255)));
        keyView.setPadding(dp(14), dp(10), dp(14), dp(10));
        keyView.setSingleLine(true);
        LinearLayout.LayoutParams keyLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        keyLp.setMargins(dp(4), dp(4), dp(4), dp(4));
        keyView.setLayoutParams(keyLp);
        root.addView(keyView);

        LinearLayout voiceButtons = new LinearLayout(this);
        voiceButtons.setOrientation(LinearLayout.HORIZONTAL);
        Button saveKey = makeButton("Salvar chave");
        saveKey.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveFishKey(keyView.getText().toString().trim());
            }
        });
        voiceButtons.addView(saveKey);
        Button testVoice = makeButton("Testar voz");
        testVoice.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                speak("Olá, Igor. Jarvis online, pronto para ajudar, senhor.");
            }
        });
        voiceButtons.addView(testVoice);
        Button original = makeButton("Áudio original");
        original.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                playOriginalAudio();
            }
        });
        voiceButtons.addView(original);
        root.addView(voiceButtons);

        Button deleteKey = makeButton("Apagar chave salva");
        deleteKey.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.edit().remove(KEY_FISH).apply();
                keyView.setText("");
                refreshVoiceStatus();
                toast("Chave apagada. Usando a voz reserva.");
            }
        });
        root.addView(deleteKey);

        TextView remindersTitle = label("Lembretes", 19, CYAN, true);
        remindersTitle.setPadding(0, dp(18), 0, dp(4));
        root.addView(remindersTitle);

        remindersView = label("", 14, MUTED, false);
        root.addView(remindersView);

        FrameLayout frame = new FrameLayout(this);
        frame.addView(rootScroll);
        snowView = new SnowView(this);
        snowView.setSnowing(christmasMode);
        frame.addView(snowView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Bolha flutuante da imagem (dentro do Jarvis, arrastável)
        floatBubbleView = new ImageView(this);
        floatBubbleView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        floatBubbleView.setBackground(glassBg(false));
        floatBubbleView.setPadding(dp(4), dp(4), dp(4), dp(4));
        floatBubbleView.setElevation(dp(14));
        floatBubbleView.setContentDescription("Imagem flutuante. Toque para abrir grande.");
        FrameLayout.LayoutParams bubbleLp = new FrameLayout.LayoutParams(dp(104), dp(104));
        bubbleLp.gravity = Gravity.BOTTOM | Gravity.END;
        bubbleLp.setMargins(dp(12), dp(12), dp(16), dp(120));
        floatBubbleView.setLayoutParams(bubbleLp);
        floatBubbleView.setVisibility(View.GONE);
        floatBubbleView.setOnTouchListener(new View.OnTouchListener() {
            private float downX;
            private float downY;
            private int startLeft;
            private int startTop;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                FrameLayout.LayoutParams lp =
                        (FrameLayout.LayoutParams) v.getLayoutParams();
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        downY = event.getRawY();
                        startLeft = v.getLeft();
                        startTop = v.getTop();
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = event.getRawX() - downX;
                        float dy = event.getRawY() - downY;
                        if (Math.abs(dx) > dp(8) || Math.abs(dy) > dp(8)) moved = true;
                        if (moved) {
                            lp.gravity = Gravity.TOP | Gravity.START;
                            lp.leftMargin = Math.max(0, startLeft + Math.round(dx));
                            lp.topMargin = Math.max(0, startTop + Math.round(dy));
                            lp.rightMargin = 0;
                            lp.bottomMargin = 0;
                            v.setLayoutParams(lp);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        if (!moved) openFloatImage();
                        return true;
                    default:
                        return true;
                }
            }
        });
        frame.addView(floatBubbleView);

        // Imagem grande em tela cheia (abre no "iniciar" ou tocando na bolha)
        floatOverlay = new FrameLayout(this);
        floatOverlay.setBackgroundColor(Color.argb(228, 2, 10, 22));
        floatOverlay.setVisibility(View.GONE);
        floatOverlay.setElevation(dp(20));
        floatFullView = new ImageView(this);
        floatFullView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        floatFullView.setContentDescription("Imagem flutuante aberta. Toque para fechar.");
        floatOverlay.addView(floatFullView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Button closeFloatButton = makeButton("✕ Fechar imagem");
        closeFloatButton.setTextSize(17);
        closeFloatButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeFloatImage();
            }
        });
        FrameLayout.LayoutParams closeLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(58));
        closeLp.gravity = Gravity.TOP | Gravity.END;
        closeLp.setMargins(dp(12), dp(16), dp(16), dp(12));
        closeFloatButton.setLayoutParams(closeLp);
        floatOverlay.addView(closeFloatButton);
        floatOverlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeFloatImage();
            }
        });
        frame.addView(floatOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(frame);
        loadFloatImage();
    }

    private void setStatus(String text) {
        statusView.setText(text);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    private void updateClock() {
        SimpleDateFormat fmt = new SimpleDateFormat("HH:mm:ss  •  dd/MM/yyyy", PT_BR);
        String extra = "";
        if (stopwatchRunning || stopwatchAccumulated > 0) {
            long elapsed = stopwatchAccumulated
                    + (stopwatchRunning ? SystemClock.elapsedRealtime() - stopwatchStart : 0);
            extra = "  •  Cronômetro " + formatDuration(elapsed);
        }
        clockView.setText(fmt.format(new Date()) + extra);
    }

    private String formatDuration(long ms) {
        long totalSeconds = ms / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return String.format(PT_BR, "%02d:%02d", minutes, seconds);
    }

    private void appendLog(String line) {
        logView.append(line + "\n\n");
        logScroll.post(new Runnable() {
            @Override
            public void run() {
                logScroll.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    private void logUser(String text) {
        appendLog("Você: " + text);
    }

    private void logJarvis(String text) {
        appendLog("Jarvis: " + text);
    }

    // ------------------------------------------------------------- Speech

    private void initTts() {
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                if (status == TextToSpeech.SUCCESS && tts != null) {
                    int result = tts.setLanguage(PT_BR);
                    ttsReady = result != TextToSpeech.LANG_MISSING_DATA
                            && result != TextToSpeech.LANG_NOT_SUPPORTED;
                    // Fallback voice tuned toward the reference audio (high pitch).
                    tts.setPitch(1.35f);
                    tts.setSpeechRate(0.98f);
                    tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                        @Override
                        public void onStart(String utteranceId) {
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    reactor.setMode(ReactorView.MODE_SPEAKING);
                                }
                            });
                        }

                        @Override
                        public void onDone(String utteranceId) {
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    reactor.setMode(ReactorView.MODE_IDLE);
                                    setStatus("Pronto. Toque no reator para falar.");
                                }
                            });
                        }

                        @Override
                        public void onError(String utteranceId) {
                            onDone(utteranceId);
                        }
                    });
                }
            }
        });
    }

    private String fishKey() {
        String key = prefs.getString(KEY_FISH, "");
        return key == null ? "" : key.trim();
    }

    private String voiceMode() {
        String mode = prefs.getString(KEY_VOICE_MODE, MODE_AUDIO);
        if (MODE_JARVIS_STYLE.equals(mode) || MODE_JARVIS_SAMPLE.equals(mode)) return mode;
        return MODE_AUDIO;
    }

    private void setVoiceMode(String mode, boolean announce) {
        if (mode.equals(voiceMode())) {
            refreshVoiceStatus();
            if (announce) {
                setStatus("Essa voz já está ativada, senhor. Toque no reator para falar.");
            }
            return;
        }
        prefs.edit().putString(KEY_VOICE_MODE, mode).apply();
        refreshVoiceStatus();
        if (announce) {
            if (MODE_JARVIS_STYLE.equals(mode)) {
                speak("Boa noite, senhor Igor. Voz estilo Jarvis ativada. Todos os sistemas online.");
            } else if (MODE_JARVIS_SAMPLE.equals(mode)) {
                speak("Boa noite, senhor Igor. Eu sou o Jarvis, seu assistente pessoal. Todos os sistemas estão online e prontos para ajudar.");
            } else {
                speak("Voz do seu áudio ativada, senhor.");
            }
        }
    }

    private void refreshVoiceStatus() {
        String mode = voiceMode();
        boolean jarvisStyle = MODE_JARVIS_STYLE.equals(mode);
        boolean jarvisSample = MODE_JARVIS_SAMPLE.equals(mode);
        if (audioVoiceButton != null) {
            audioVoiceButton.setText((!jarvisStyle && !jarvisSample ? "● " : "○ ") + "Voz do seu áudio");
        }
        if (jarvisVoiceButton != null) {
            jarvisVoiceButton.setText((jarvisStyle ? "● " : "○ ") + "Voz estilo Jarvis do filme");
        }
        if (sampleVoiceButton != null) {
            sampleVoiceButton.setText((jarvisSample ? "● " : "○ ") + "Voz \u201CEu sou Jarvis\u201D");
        }
        String active = jarvisSample ? "Voz ativa: \u201CEu sou Jarvis\u201D. "
                : jarvisStyle ? "Voz ativa: estilo Jarvis do filme. " : "Voz ativa: do seu áudio. ";
        if (!fishKey().isEmpty()) {
            voiceStatusView.setText(active + "✅ Fish Audio conectado (modelo grátis).");
        } else {
            voiceStatusView.setText(active + "⚠️ Sem chave: usando a voz reserva do celular.");
        }
    }

    /** Speaks with the cloned reference voice when a Fish key is saved; falls back to device TTS. */
    private void speak(final String text) {
        final int seq = speakSeq.incrementAndGet();
        stopPlayer();
        if (tts != null) tts.stop();
        logJarvis(text);
        final String key = fishKey();
        final String mode = voiceMode();
        final boolean jarvisStyle = !MODE_AUDIO.equals(mode);
        if (key.isEmpty()) {
            speakFallback(text, jarvisStyle);
            return;
        }
        reactor.setMode(ReactorView.MODE_THINKING);
        setStatus(MODE_JARVIS_SAMPLE.equals(mode) ? "Gerando a voz \u201CEu sou Jarvis\u201D…"
                : jarvisStyle ? "Gerando a voz estilo Jarvis…" : "Gerando a voz do seu áudio…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    byte[] audio = fishSynthesize(key, text, mode);
                    if (seq != speakSeq.get()) return; // a newer phrase superseded this one
                    final File file = new File(getCacheDir(), "jarvis-voz-" + seq + ".mp3");
                    FileOutputStream fos = new FileOutputStream(file);
                    fos.write(audio);
                    fos.close();
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            playAudioFile(file, text, jarvisStyle);
                        }
                    });
                } catch (final Exception e) {
                    if (seq != speakSeq.get()) return;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            setStatus("A voz do Fish Audio falhou agora; usando a voz reserva.");
                            speakFallback(text, jarvisStyle);
                        }
                    });
                }
            }
        }).start();
    }

    private void speakFallback(String text, boolean jarvisStyle) {
        if (ttsReady && tts != null) {
            // Butler style: deep, calm and measured. Reference-audio style: high pitch.
            tts.setPitch(jarvisStyle ? 0.78f : 1.35f);
            tts.setSpeechRate(jarvisStyle ? 0.90f : 0.98f);
            reactor.setMode(ReactorView.MODE_SPEAKING);
            setStatus(jarvisStyle ? "Falando com a voz reserva estilo Jarvis…" : "Falando com a voz reserva…");
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis-fala");
        } else {
            reactor.setMode(ReactorView.MODE_IDLE);
            setStatus("Voz do celular ainda carregando. Tente de novo em instantes.");
        }
    }

    private void stopPlayer() {
        stopChristmasBells();
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
            }
            player.release();
            player = null;
        }
    }

    private void playAudioFile(File file, final String fallbackText, final boolean jarvisStyle) {
        stopPlayer();
        if (tts != null) tts.stop();
        try {
            player = new MediaPlayer();
            player.setDataSource(file.getAbsolutePath());
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mp) {
                    reactor.setMode(ReactorView.MODE_SPEAKING);
                    setStatus(jarvisStyle ? "Falando com a voz estilo Jarvis…" : "Falando com a voz do seu áudio…");
                    mp.start();
                }
            });
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    reactor.setMode(ReactorView.MODE_IDLE);
                    setStatus("Pronto. Toque no reator para falar.");
                }
            });
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer mp, int what, int extra) {
                    speakFallback(fallbackText, jarvisStyle);
                    return true;
                }
            });
            player.prepareAsync();
        } catch (Exception e) {
            speakFallback(fallbackText, jarvisStyle);
        }
    }

    private void playOriginalAudio() {
        stopPlayer();
        if (tts != null) tts.stop();
        try {
            AssetFileDescriptor afd = getAssets().openFd(REFERENCE_ASSET);
            player = new MediaPlayer();
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mp) {
                    reactor.setMode(ReactorView.MODE_SPEAKING);
                    setStatus("Tocando o áudio original…");
                    mp.start();
                }
            });
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    reactor.setMode(ReactorView.MODE_IDLE);
                    setStatus("Pronto. Toque no reator para falar.");
                }
            });
            player.prepareAsync();
            logJarvis("Tocando o áudio original da voz, senhor.");
        } catch (Exception e) {
            toast("Não consegui tocar o áudio original.");
        }
    }

    private byte[] referenceAudioBytes() throws IOException {
        if (referenceAudio == null) {
            InputStream in = getAssets().open(REFERENCE_ASSET);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            in.close();
            referenceAudio = out.toByteArray();
        }
        return referenceAudio;
    }

    private byte[] fishSynthesize(String key, String text, String mode) throws IOException {
        if (MODE_JARVIS_STYLE.equals(mode)) {
            String json = "{\"text\":" + jsonString(text)
                    + ",\"format\":\"mp3\""
                    + ",\"reference_id\":\"" + JARVIS_STYLE_REFERENCE_ID + "\"}";
            return fishPost(key, json.getBytes(StandardCharsets.UTF_8), "application/json");
        }
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        MsgPack.writeMapHeader(body, 3);
        MsgPack.writeString(body, "text");
        MsgPack.writeString(body, text);
        MsgPack.writeString(body, "format");
        MsgPack.writeString(body, "mp3");
        MsgPack.writeString(body, "references");
        MsgPack.writeArrayHeader(body, 1);
        MsgPack.writeMapHeader(body, 2);
        MsgPack.writeString(body, "audio");
        MsgPack.writeBin(body, MODE_JARVIS_SAMPLE.equals(mode)
                ? jarvisSampleBytes() : referenceAudioBytes());
        MsgPack.writeString(body, "text");
        MsgPack.writeString(body, MODE_JARVIS_SAMPLE.equals(mode)
                ? JARVIS_SAMPLE_TEXT : REFERENCE_TEXT);

        return fishPost(key, body.toByteArray(), "application/msgpack");
    }

    private String jsonString(String value) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"' || c == '\\') {
                sb.append('\\').append(c);
            } else if (c == '\n') {
                sb.append("\\n");
            } else if (c == '\r') {
                sb.append("\\r");
            } else if (c == '\t') {
                sb.append("\\t");
            } else if (c < 0x20) {
                sb.append(String.format(Locale.US, "\\u%04x", (int) c));
            } else {
                sb.append(c);
            }
        }
        return sb.append('"').toString();
    }

    private byte[] jarvisSampleBytes() throws IOException {
        if (jarvisSampleAudio == null) {
            InputStream in = getAssets().open(JARVIS_SAMPLE_ASSET);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            in.close();
            jarvisSampleAudio = out.toByteArray();
        }
        return jarvisSampleAudio;
    }

    private byte[] fishPost(String key, byte[] payload, String contentType) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL("https://api.fish.audio/v1/tts").openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(90000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Authorization", "Bearer " + key);
        conn.setRequestProperty("Content-Type", contentType);
        conn.setRequestProperty("model", "s3-pro-free");
        conn.setFixedLengthStreamingMode(payload.length);
        conn.getOutputStream().write(payload);
        conn.getOutputStream().close();

        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            throw new IOException("Fish Audio respondeu " + code);
        }
        InputStream in = conn.getInputStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        in.close();
        conn.disconnect();
        if (out.size() == 0) throw new IOException("Fish Audio retornou áudio vazio");
        return out.toByteArray();
    }

    private void saveFishKey(final String key) {
        if (key.isEmpty()) {
            toast("Cole a chave primeiro, senhor.");
            return;
        }
        setStatus("Conferindo a chave no Fish Audio…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean rejected = false;
                boolean checked = false;
                try {
                    HttpURLConnection conn = (HttpURLConnection)
                            new URL("https://api.fish.audio/apikey/self").openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(20000);
                    conn.setRequestProperty("Authorization", "Bearer " + key);
                    int code = conn.getResponseCode();
                    checked = true;
                    rejected = code == 401 || code == 403;
                    conn.disconnect();
                } catch (Exception ignored) {
                    // No connection to check: save anyway, first speech will confirm.
                }
                final boolean finalRejected = rejected;
                final boolean finalChecked = checked;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (finalRejected) {
                            setStatus("Essa chave foi recusada pelo Fish Audio. Confira e tente de novo.");
                            toast("Chave recusada pelo Fish Audio.");
                            return;
                        }
                        prefs.edit().putString(KEY_FISH, key).apply();
                        keyView.setText("");
                        refreshVoiceStatus();
                        setStatus(finalChecked
                                ? "Chave salva e conferida. Toque em Testar voz."
                                : "Chave salva. Toque em Testar voz para confirmar.");
                        toast("Chave salva neste celular.");
                    }
                });
            }
        }).start();
    }

    // ---------------------------------------------------------- Listening

    private void requestPermissionsIfNeeded() {
        List<String> needed = new ArrayList<String>();
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECORD_AUDIO);
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (!needed.isEmpty()) {
            requestPermissions(needed.toArray(new String[0]), 10);
        }
    }

    private void toggleListening() {
        if (listening) {
            stopListening();
        } else {
            startListening();
        }
    }

    private void startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 11);
            toast("Permita o microfone para o Jarvis ouvir você.");
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast("Este celular não tem reconhecimento de voz. Digite o comando.");
            return;
        }
        stopPlayer();
        if (tts != null) tts.stop();
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener() {
                @Override
                public void onReadyForSpeech(Bundle params) {
                    listening = true;
                    reactor.setMode(ReactorView.MODE_LISTENING);
                    setStatus("Ouvindo… pode falar, senhor.");
                }

                @Override
                public void onBeginningOfSpeech() {
                }

                @Override
                public void onRmsChanged(float rmsdB) {
                }

                @Override
                public void onBufferReceived(byte[] buffer) {
                }

                @Override
                public void onEndOfSpeech() {
                    listening = false;
                    reactor.setMode(ReactorView.MODE_THINKING);
                    setStatus("Entendendo…");
                }

                @Override
                public void onError(int error) {
                    listening = false;
                    reactor.setMode(ReactorView.MODE_IDLE);
                    if (error == SpeechRecognizer.ERROR_NO_MATCH
                            || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        setStatus("Não ouvi nada. Toque no reator e tente de novo.");
                    } else if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        setStatus("Sem permissão de microfone. Libere nas configurações do app.");
                    } else {
                        setStatus("O microfone falhou agora. Você pode digitar o comando.");
                    }
                }

                @Override
                public void onResults(Bundle results) {
                    listening = false;
                    ArrayList<String> matches =
                            results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (matches != null && !matches.isEmpty()) {
                        handleCommand(matches.get(0));
                    } else {
                        reactor.setMode(ReactorView.MODE_IDLE);
                        setStatus("Não entendi. Tente de novo, senhor.");
                    }
                }

                @Override
                public void onPartialResults(Bundle partialResults) {
                    ArrayList<String> matches =
                            partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (matches != null && !matches.isEmpty()) {
                        setStatus("Ouvindo: " + matches.get(0));
                    }
                }

                @Override
                public void onEvent(int eventType, Bundle params) {
                }
            });
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        listening = true;
        reactor.setMode(ReactorView.MODE_LISTENING);
        setStatus("Ouvindo… pode falar, senhor.");
        recognizer.startListening(intent);
    }

    private void stopListening() {
        listening = false;
        if (recognizer != null) recognizer.stopListening();
        reactor.setMode(ReactorView.MODE_IDLE);
        setStatus("Pronto. Toque no reator para falar.");
    }


    // ------------------------------------------------- Armadura Mark VII

    private int batteryPercent() {
        try {
            Intent intent = registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (intent != null) {
                int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
                if (level >= 0 && scale > 0) return Math.round(level * 100f / scale);
            }
        } catch (Exception ignored) {
        }
        return -1;
    }

    private boolean isCharging() {
        try {
            Intent intent = registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (intent != null) {
                int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                return status == BatteryManager.BATTERY_STATUS_CHARGING
                        || status == BatteryManager.BATTERY_STATUS_FULL;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private String networkStatus() {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                NetworkInfo info = cm.getActiveNetworkInfo();
                if (info != null && info.isConnected()) {
                    if (info.getType() == ConnectivityManager.TYPE_WIFI) return "Wi-Fi conectado";
                    if (info.getType() == ConnectivityManager.TYPE_MOBILE) return "dados móveis";
                    return "conectada";
                }
            }
        } catch (Exception ignored) {
        }
        return "sem conexão";
    }

    private String voiceLabel() {
        String mode = voiceMode();
        if (MODE_JARVIS_SAMPLE.equals(mode)) return "\u201CEu sou Jarvis\u201D";
        if (MODE_JARVIS_STYLE.equals(mode)) return "estilo Jarvis do filme";
        return "do seu áudio";
    }

    private String armorDiagnosticText() {
        int battery = batteryPercent();
        String batteryText = battery >= 0
                ? battery + "%" + (isCharging() ? " (carregando)" : "")
                : "não detectada";
        boolean micOk = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
        int musicCount = prefs.getInt("music_count", 0);
        String musicText = currentMusicFile() != null
                ? (musicCount > 1 ? musicCount + " músicas salvas" : "música salva, fale \u201Ciniciar\u201D")
                : "nenhuma salva (toque em Escolher música)";
        return "🛡 ARMADURA MARK VII — DIAGNÓSTICO\n"
                + "⚡ Reator Arc: online"
                + (combatMode ? " a 100% (modo combate)" : "") + "\n"
                + "🔋 Bateria do aparelho: " + batteryText + "\n"
                + "🎙 Microfone: " + (micOk ? "pronto" : "sem permissão") + "\n"
                + "🗣 Voz: " + voiceLabel()
                + (fishKey().isEmpty() ? " (voz reserva)" : " (Fish Audio)") + "\n"
                + "🌐 Rede: " + networkStatus() + "\n"
                + "🎵 Música: " + musicText + "\n"
                + "🖼 Imagem flutuante: "
                + (hasFloatImage()
                        ? "pronta (fale \u201Ciniciar\u201D para abrir)"
                        : "nenhuma (toque em Escolher imagem flutuante)") + "\n"
                + "🎅 Músicas de Natal: "
                + (christmasPlaylistCount() > 0
                        ? christmasPlaylistCount() + " salva(s) — "
                                + joinNames(christmasPlaylistNames())
                        : "nenhuma salva (toque em Escolher músicas de Natal)") + "\n"
                + "⏰ Lembretes: " + loadReminders().size() + " salvo(s)\n"
                + "🔴 Modo: " + (combatMode ? "COMBATE" : "normal") + "\n"
                + "🎄 Modo Natal: " + (christmasMode ? "ligado" : "desligado")
                + " • " + christmasCountdownText();
    }

    private void showArmorStatus(boolean speakIt) {
        if (armorView != null) armorView.setText(armorDiagnosticText());
        if (speakIt) {
            int battery = batteryPercent();
            speak("Status da armadura Mark sete, senhor. Reator online"
                    + (combatMode ? " a cem por cento, modo combate ativado" : "")
                    + (battery >= 0 ? ". Bateria em " + battery + " por cento" : "")
                    + ". Rede: " + networkStatus()
                    + ". Microfone "
                    + (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                            == PackageManager.PERMISSION_GRANTED ? "pronto" : "sem permissão")
                    + ". Todos os sistemas operacionais.");
        }
    }

    private void bootSystems(boolean speakIt) {
        boolean micOk = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
        int battery = batteryPercent();
        String checklist = "J.A.R.V.I.S. — INICIALIZANDO SISTEMAS\n"
                + "✓ Reator Arc ............ online\n"
                + "✓ Bateria ............... " + (battery >= 0 ? battery + "%" : "ok") + "\n"
                + (micOk ? "✓" : "⚠") + " Microfone ............. "
                + (micOk ? "pronto" : "sem permissão") + "\n"
                + "✓ Voz ................... " + voiceLabel() + "\n"
                + "✓ Rede .................. " + networkStatus() + "\n"
                + "✓ Música ................ "
                + (currentMusicFile() != null ? "pronta" : "aguardando escolha") + "\n"
                + "✓ Músicas de Natal ...... "
                + (christmasPlaylistCount() > 0
                        ? "prontas 🎅 (" + christmasPlaylistCount() + ")"
                        : "aguardando escolha") + "\n"
                + "✓ Lembretes ............. " + loadReminders().size() + " salvo(s)\n"
                + "✓ Modo Natal ............ "
                + (christmasMode ? "ligado 🎄 " + christmasCountdownText() : "desligado") + "\n"
                + "✓ Armadura Mark VII ..... " + (combatMode ? "MODO COMBATE" : "pronta");
        if (armorView != null) armorView.setText(checklist);
        logJarvis(christmasMode
                ? "Sistemas iniciados, senhor. Feliz Natal! 🎄 " + christmasCountdownText() + "."
                : "Sistemas iniciados, senhor. Armadura Mark VII pronta.");
        reactor.setMode(ReactorView.MODE_THINKING);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                reactor.setMode(ReactorView.MODE_IDLE);
                showArmorStatus(false);
            }
        }, 1800);
        if (speakIt) {
            speak("Iniciando sistemas, senhor. Reator online, armadura Mark sete pronta. "
                    + "Todos os sistemas operacionais.");
        }
    }

    private void applyTitleSubtitle() {
        if (titleView != null) {
            titleView.setText(christmasMode ? "🎄 IGOR JARVIS 🎄" : "IGOR JARVIS");
            titleView.setTextColor(combatMode ? Color.rgb(255, 180, 60)
                    : christmasMode ? Color.rgb(255, 210, 100) : CYAN);
        }
        if (subtitleView != null) {
            subtitleView.setText(combatMode
                    ? (christmasMode
                            ? "🔴 MODO COMBATE 🎄 Edição de Natal — Mark VII"
                            : "🔴 MODO COMBATE — Armadura Mark VII")
                    : christmasMode
                    ? "🎄 Edição de Natal • Feliz Natal, senhor Igor"
                    : "Assistente de voz do Igor • Armadura Mark VII");
        }
    }

    private void refreshButtonBackgrounds() {
        if (rootScrollView != null) rootScrollView.invalidate();
        for (Button b : allButtons) {
            if (b == instagramButton) continue;
            StateListDrawable states = new StateListDrawable();
            states.addState(new int[]{android.R.attr.state_pressed}, glassBg(true));
            states.addState(new int[]{}, glassBg(false));
            b.setBackground(states);
        }
        applyInstagramButtonBg();
    }

    private void setCombatMode(boolean on, boolean announce) {
        combatMode = on;
        prefs.edit().putBoolean(KEY_COMBAT, on).apply();
        if (reactor != null) reactor.setCombatMode(on);
        applyTitleSubtitle();
        if (combatButton != null) {
            combatButton.setText(on ? "🔵 Modo normal" : "🔴 Modo combate");
        }
        refreshButtonBackgrounds();
        showArmorStatus(false);
        if (announce) {
            speak(on
                    ? "Modo combate ativado, senhor. Reator a cem por cento. Armadura Mark sete pronta para a batalha."
                    : "Modo normal, senhor. Sistemas em repouso.");
        }
    }

    // ------------------------------------------------------ Edição de Natal

    private int daysUntilChristmas() {
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        Calendar christmas = Calendar.getInstance();
        christmas.set(Calendar.MONTH, Calendar.DECEMBER);
        christmas.set(Calendar.DAY_OF_MONTH, 25);
        christmas.set(Calendar.HOUR_OF_DAY, 0);
        christmas.set(Calendar.MINUTE, 0);
        christmas.set(Calendar.SECOND, 0);
        christmas.set(Calendar.MILLISECOND, 0);
        if (today.after(christmas)) {
            christmas.add(Calendar.YEAR, 1);
        }
        long diffMs = christmas.getTimeInMillis() - today.getTimeInMillis();
        return (int) Math.round(diffMs / 86400000.0);
    }

    private String christmasCountdownText() {
        int days = daysUntilChristmas();
        if (days == 0) return "🎅 O Natal é hoje! Feliz Natal!";
        if (days == 1) return "🎅 Falta 1 dia para o Natal (25/12)";
        return "🎅 Faltam " + days + " dias para o Natal (25/12)";
    }

    private void setChristmasMode(boolean on, boolean announce) {
        christmasMode = on;
        prefs.edit().putBoolean(KEY_XMAS, on).apply();
        if (reactor != null) reactor.setChristmasMode(on);
        if (snowView != null) snowView.setSnowing(on);
        applyTitleSubtitle();
        if (christmasButton != null) {
            christmasButton.setText(on ? "🎄 Modo Natal: ligado" : "🎄 Modo Natal");
        }
        refreshButtonBackgrounds();
        showArmorStatus(false);
        if (announce) {
            speak(on
                    ? "Modo Natal ativado, senhor Igor! Feliz Natal! "
                            + christmasCountdownText().replace("🎅 ", "") + "."
                    : "Modo Natal desligado, senhor. De volta ao normal.");
        }
    }

    // ------------------------------------------ Playlist de Natal (v2.6)

    private File christmasPlaylistDir() {
        File dir = new File(getFilesDir(), XMAS_PLAYLIST_DIR);
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private File christmasTrackFile(int index) {
        return new File(christmasPlaylistDir(), "natal-" + (index + 1) + ".mp3");
    }

    private List<String> christmasPlaylistNames() {
        List<String> names = new ArrayList<String>();
        String raw = prefs.getString(KEY_XMAS_PLAYLIST_NAMES, "");
        if (raw != null && !raw.trim().isEmpty()) {
            for (String part : raw.split("\u001f")) {
                if (!part.trim().isEmpty()) names.add(part.trim());
            }
        }
        return names;
    }

    private void saveChristmasPlaylistNames(List<String> names) {
        StringBuilder sb = new StringBuilder();
        for (String name : names) {
            if (sb.length() > 0) sb.append('\u001f');
            sb.append(name.replace('\u001f', ' ').replace('\n', ' '));
        }
        prefs.edit().putString(KEY_XMAS_PLAYLIST_NAMES, sb.toString()).apply();
    }

    private int christmasPlaylistCount() {
        int count = 0;
        List<String> names = christmasPlaylistNames();
        for (int i = 0; i < names.size(); i++) {
            File f = christmasTrackFile(i);
            if (f.exists() && f.length() > 0) count++;
        }
        return count;
    }

    private String joinNames(List<String> names) {
        StringBuilder sb = new StringBuilder();
        for (String name : names) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(name);
        }
        return sb.toString();
    }

    /** v2.5 -> v2.6: a música de Natal única vira a 1ª da playlist. */
    private void migrateChristmasPlaylist() {
        try {
            if (!christmasPlaylistNames().isEmpty()) return;
            File legacy = new File(getFilesDir(), XMAS_MUSIC_FILE);
            if (!legacy.exists() || legacy.length() == 0) return;
            File dest = christmasTrackFile(0);
            boolean moved = legacy.renameTo(dest);
            if (!moved) {
                InputStream in = new java.io.FileInputStream(legacy);
                FileOutputStream fos = new FileOutputStream(dest);
                byte[] buffer = new byte[16384];
                int read;
                while ((read = in.read(buffer)) != -1) fos.write(buffer, 0, read);
                fos.close();
                in.close();
                legacy.delete();
            }
            String name = prefs.getString(KEY_XMAS_MUSIC_NAME, "");
            if (name == null || name.trim().isEmpty()) name = "música de Natal salva";
            List<String> names = new ArrayList<String>();
            names.add(name.trim());
            saveChristmasPlaylistNames(names);
            prefs.edit().putInt(KEY_XMAS_PLAYLIST_INDEX, 0).apply();
        } catch (Exception ignored) {
        }
    }

    private void refreshChristmasMusicLabel() {
        if (christmasMusicView == null) return;
        int count = christmasPlaylistCount();
        if (count > 0) {
            String text = "🎅 Playlist de Natal: " + count
                    + (count == 1 ? " música salva" : " músicas salvas");
            if (christmasNowPlaying != null) {
                text += "\n▶ Tocando agora: " + christmasNowPlaying;
            } else {
                text += "\nFale \u201Cmúsica de natal\u201D para tocar.";
            }
            christmasMusicView.setText(text);
        } else {
            christmasMusicView.setText("🎅 Nenhuma música de Natal salva ainda.\n"
                    + "Toque em Escolher músicas de Natal e selecione os MP3s uma vez.");
        }
    }

    private void pickChristmasMusicFile() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES,
                    new String[]{"audio/*", "application/octet-stream"});
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(intent, REQ_PICK_XMAS_MUSIC);
            setStatus("Escolha uma ou várias músicas de Natal no celular, senhor "
                    + "(segure o dedo para escolher várias, ex.: Jingle Bell Rock "
                    + "e Natal Todo Dia).");
        } catch (Exception e) {
            toast("Não consegui abrir os arquivos do celular.");
        }
    }

    private void playChristmasTrack(int index) {
        playChristmasTrack(index, christmasPlaylistNames().size());
    }

    private void playChristmasTrack(int index, int attemptsLeft) {
        List<String> names = christmasPlaylistNames();
        if (names.isEmpty()) {
            pickChristmasMusicFile();
            return;
        }
        if (index < 0 || index >= names.size()) index = 0;
        File file = christmasTrackFile(index);
        if (!file.exists() || file.length() == 0) {
            // arquivo sumiu: tenta a próxima, sem travar
            if (names.size() > 1 && attemptsLeft > 1) {
                playChristmasTrack((index + 1) % names.size(), attemptsLeft - 1);
            } else {
                logJarvis("Não achei a música de Natal salva, senhor. "
                        + "Escolha ela de novo, por favor.");
                pickChristmasMusicFile();
            }
            return;
        }
        prefs.edit().putInt(KEY_XMAS_PLAYLIST_INDEX, index).apply();
        christmasNowPlaying = names.get(index);
        refreshChristmasMusicLabel();
        logJarvis("🎅 Tocando a música de Natal, senhor: " + christmasNowPlaying
                + " (" + (index + 1) + " de " + names.size() + ")");
        playLocalMusic(file, true);
    }

    /** "Música de natal": toca a playlist; vazia, abre o seletor. */
    private void playChristmasMusic() {
        if (christmasPlaylistCount() > 0) {
            int index = prefs.getInt(KEY_XMAS_PLAYLIST_INDEX, 0);
            playChristmasTrack(index);
        } else {
            logJarvis("Ainda não há músicas de Natal salvas, senhor. "
                    + "Escolha os MP3s uma vez aqui e elas ficam salvas no Jarvis. "
                    + "Para os sinos, fale \u201Ctocar sinos\u201D.");
            pickChristmasMusicFile();
        }
    }

    private void playNextChristmasMusic() {
        List<String> names = christmasPlaylistNames();
        if (names.isEmpty() || christmasPlaylistCount() == 0) {
            logJarvis("Ainda não há músicas de Natal salvas, senhor. "
                    + "Escolha os MP3s uma vez aqui.");
            pickChristmasMusicFile();
            return;
        }
        if (names.size() == 1) {
            speak("Só há uma música de Natal salva, senhor. "
                    + "Toque em Escolher músicas de Natal para adicionar mais.");
            return;
        }
        int index = (prefs.getInt(KEY_XMAS_PLAYLIST_INDEX, 0) + 1) % names.size();
        logJarvis("Próxima música de Natal, senhor. 🎅");
        playChristmasTrack(index);
    }

    private String displayNameForUri(Uri uri) {
        String name = null;
        try {
            Cursor cursor = getContentResolver().query(uri,
                    new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (cursor != null) {
                if (cursor.moveToFirst()) name = cursor.getString(0);
                cursor.close();
            }
        } catch (Exception ignored) {
        }
        if (name == null || name.trim().isEmpty()) {
            String segment = uri.getLastPathSegment();
            name = segment == null ? "música de Natal" : segment;
            int slash = name.lastIndexOf('/');
            if (slash >= 0 && slash + 1 < name.length()) name = name.substring(slash + 1);
        }
        return name.trim();
    }

    private void stopChristmasBells() {
        bellsSeq.incrementAndGet();
        if (christmasTrack != null) {
            try {
                christmasTrack.stop();
            } catch (Exception ignored) {
            }
            christmasTrack.release();
            christmasTrack = null;
        }
    }

    /** "Jingle Bells" (domínio público) sintetizado com tons de sino no próprio app. */
    private void playChristmasBells() {
        stopPlayer();
        if (tts != null) tts.stop();
        final int seq = bellsSeq.incrementAndGet();
        logJarvis("🔔 Tocando os sinos de Natal, senhor. Feliz Natal! 🎄");
        setStatus("🔔 Tocando os sinos de Natal… fale \u201Cparar música\u201D para parar.");
        reactor.setMode(ReactorView.MODE_SPEAKING);
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    // Notas: {frequência Hz, duração em tempos}. 0 = pausa.
                    double[][] notes = {
                            {329.63, 1}, {329.63, 1}, {329.63, 2},
                            {329.63, 1}, {329.63, 1}, {329.63, 2},
                            {329.63, 1}, {392.00, 1}, {261.63, 1.5}, {293.66, 0.5}, {329.63, 4},
                            {349.23, 1}, {349.23, 1}, {349.23, 1.5}, {349.23, 0.5},
                            {349.23, 1}, {329.63, 1}, {329.63, 0.5}, {329.63, 0.5},
                            {329.63, 1}, {293.66, 1}, {293.66, 1}, {329.63, 1},
                            {293.66, 2}, {392.00, 2},
                            {329.63, 1}, {329.63, 1}, {329.63, 2},
                            {329.63, 1}, {329.63, 1}, {329.63, 2},
                            {329.63, 1}, {392.00, 1}, {261.63, 1.5}, {293.66, 0.5}, {329.63, 4},
                            {349.23, 1}, {349.23, 1}, {349.23, 1.5}, {349.23, 0.5},
                            {349.23, 1}, {329.63, 1}, {329.63, 0.5}, {329.63, 0.5},
                            {392.00, 1}, {392.00, 1}, {349.23, 1}, {293.66, 1},
                            {261.63, 4}
                    };
                    final int sampleRate = 44100;
                    final double beatSeconds = 0.27;
                    double totalBeats = 0;
                    for (double[] n : notes) totalBeats += n[1];
                    int totalSamples = (int) (totalBeats * beatSeconds * sampleRate);
                    short[] pcm = new short[totalSamples];
                    int pos = 0;
                    for (double[] note : notes) {
                        int count = (int) (note[1] * beatSeconds * sampleRate);
                        double freq = note[0];
                        for (int i = 0; i < count && pos < totalSamples; i++, pos++) {
                            double t = i / (double) sampleRate;
                            double env = Math.exp(-3.0 * i / (double) count);
                            double sample = Math.sin(2 * Math.PI * freq * t)
                                    + 0.45 * Math.sin(2 * Math.PI * freq * 2 * t)
                                    + 0.20 * Math.sin(2 * Math.PI * freq * 3 * t)
                                    + 0.08 * Math.sin(2 * Math.PI * freq * 4.2 * t);
                            pcm[pos] = (short) (sample / 1.73 * env * 26000);
                        }
                    }
                    if (seq != bellsSeq.get()) return;
                    final AudioTrack track = new AudioTrack(
                            AudioManager.STREAM_MUSIC, sampleRate,
                            AudioFormat.CHANNEL_OUT_MONO,
                            AudioFormat.ENCODING_PCM_16BIT,
                            pcm.length * 2, AudioTrack.MODE_STATIC);
                    track.write(pcm, 0, pcm.length);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (seq != bellsSeq.get()) {
                                track.release();
                                return;
                            }
                            christmasTrack = track;
                            track.play();
                        }
                    });
                    Thread.sleep((long) (totalBeats * beatSeconds * 1000) + 300);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (seq == bellsSeq.get()) {
                                stopChristmasBells();
                                reactor.setMode(ReactorView.MODE_IDLE);
                                setStatus("Pronto. Toque no reator para falar.");
                            }
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    // ----------------------------------------------------------- Commands

    private String normalize(String text) {
        String lowered = text.toLowerCase(PT_BR).trim();
        String decomposed = Normalizer.normalize(lowered, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "");
    }

    private void handleCommand(String raw) {
        final String text = raw.trim();
        if (text.isEmpty()) return;
        logUser(text);
        String n = normalize(text);

        if (containsAny(n, "status da armadura", "diagnostico da armadura",
                "status do sistema", "como esta a armadura", "diagnostico")) {
            showArmorStatus(true);
            return;
        }
        if (containsAny(n, "modo combate", "ativar combate", "preparar para a batalha")) {
            setCombatMode(true, true);
            return;
        }
        if (containsAny(n, "modo normal", "desativar combate", "sair do combate")) {
            setCombatMode(false, true);
            return;
        }
        if (containsAny(n, "iniciar sistemas", "inicializar sistemas",
                "iniciar o sistema", "ligar sistemas", "ativar sistemas")) {
            bootSystems(true);
            return;
        }
        if (containsAny(n, "mensagens do instagram", "abrir direct", "abre o direct",
                "abra o direct", "direct do instagram", "caixa de mensagens do instagram",
                "abrir mensagens do instagram") || n.equals("direct")) {
            openInstagramDirect();
            return;
        }
        if (containsAny(n, "abrir reels", "abre os reels", "abra os reels",
                "reels do instagram", "abrir os reels") || n.equals("reels")) {
            openInstagramReels();
            return;
        }
        if (containsAny(n, "abrir instagram", "abre o instagram", "abra o instagram",
                "abrir o instagram", "abre instagram", "abrir insta", "abre o insta",
                "abrir o insta", "quero o instagram", "ir para o instagram")
                || n.equals("instagram") || n.endsWith(" instagram")) {
            openInstagram();
            return;
        }
        if (containsAny(n, "proxima musica de natal", "proxima de natal",
                "proxima natalina", "outra musica de natal",
                "trocar musica de natal")) {
            playNextChristmasMusic();
            return;
        }
        if (containsAny(n, "escolher musicas de natal", "escolher musica de natal",
                "escolhe a musica de natal", "adicionar musicas de natal",
                "adicionar musica de natal", "escolher a musica natalina",
                "escolher musicas natalinas")) {
            pickChristmasMusicFile();
            return;
        }
        if (containsAny(n, "tocar sinos", "toca sinos", "sinos de natal",
                "tocar os sinos")) {
            playChristmasBells();
            return;
        }
        if (containsAny(n, "musica de natal", "musicas de natal",
                "tocar musica natalina", "musica natalina",
                "jingle bell rock", "jingle bells", "natal todo dia",
                "playlist de natal")) {
            playChristmasMusic();
            return;
        }
        if (containsAny(n, "desligar modo natal", "desativar modo natal",
                "sair do modo natal", "tirar o natal")) {
            setChristmasMode(false, true);
            return;
        }
        if (containsAny(n, "ativar modo natal", "ligar modo natal")) {
            setChristmasMode(true, true);
            return;
        }
        if (containsAny(n, "modo natal")) {
            setChristmasMode(!christmasMode, true);
            return;
        }
        if (containsAny(n, "quantos dias para o natal", "dias para o natal",
                "contagem regressiva para o natal", "quando e o natal",
                "falta quanto para o natal")) {
            speak(christmasCountdownText().replace("🎅 ", "") + ", senhor Igor.");
            return;
        }
        if (containsAny(n, "feliz natal")) {
            speak("Feliz Natal, senhor Igor! 🎄 Que o seu Natal seja cheio de alegria. "
                    + christmasCountdownText().replace("🎅 ", "") + ".");
            return;
        }
        if (containsAny(n, "voz eu sou jarvis", "voz nova", "usar a voz nova")) {
            setVoiceMode(MODE_JARVIS_SAMPLE, true);
            return;
        }
        if (containsAny(n, "voz do jarvis do filme", "voz do tony stark", "voz estilo jarvis",
                "usar voz do jarvis", "ativar voz do jarvis")) {
            setVoiceMode(MODE_JARVIS_STYLE, true);
            return;
        }
        if (containsAny(n, "voz do meu audio", "voz do seu audio", "voltar para a outra voz")) {
            setVoiceMode(MODE_AUDIO, true);
            return;
        }
        if (containsAny(n, "fechar imagem", "fecha a imagem", "fecha imagem",
                "esconder imagem", "esconde a imagem")) {
            closeFloatImage();
            logJarvis("Imagem fechada, senhor.");
            return;
        }
        if (containsAny(n, "escolher imagem", "escolhe a imagem",
                "adicionar imagem", "trocar imagem", "trocar a imagem")) {
            pickFloatImage();
            return;
        }
        if (containsAny(n, "mostrar imagem", "abrir imagem", "abre a imagem",
                "mostra a imagem", "imagem flutuante")) {
            if (!openFloatImage()) {
                logJarvis("Ainda não há imagem flutuante, senhor. Toque em "
                        + "\u201CEscolher imagem flutuante\u201D e selecione a imagem uma vez.");
                speak("Ainda não há imagem flutuante, senhor. Toque em escolher "
                        + "imagem flutuante e selecione a imagem uma vez.");
            }
            return;
        }
        if (containsAny(n, "trocar musica do iniciar", "trocar a musica do iniciar",
                "trocar musica", "troca a musica", "trocar a musica",
                "mudar a musica do iniciar", "mudar musica do iniciar",
                "mudar a musica")) {
            pickSwapStartMusic();
            return;
        }
        if (containsAny(n, "proxima musica", "musica seguinte", "trocar de musica", "outra musica")) {
            playNextMusic();
            return;
        }
        if (containsAny(n, "escolher musica", "escolhe a musica", "escolher musicas")) {
            playMusicAfterPick = false;
            pickMusicFile();
            return;
        }
        if (containsAny(n, "parar musica", "parar a musica", "pausar musica", "para a musica")) {
            speakSeq.incrementAndGet();
            stopPlayer();
            christmasNowPlaying = null;
            refreshChristmasMusicLabel();
            if (tts != null) tts.stop();
            reactor.setMode(ReactorView.MODE_IDLE);
            speak("Música parada, senhor.");
            return;
        }
        String clean = n.replaceAll("[^a-z0-9 ]", " ").replaceAll(" +", " ").trim();
        if ((clean.equals("iniciar") || clean.equals("inicia") || clean.equals("comecar")
                || clean.startsWith("iniciar ") || clean.startsWith("inicia ")
                || containsAny(clean, "iniciar musica", "comecar musica", "tocar musica",
                        "toca a musica", "tocar a musica", "inicia a musica", "comeca a musica"))
                && !containsAny(clean, "cronometro", "timer", "temporizador")) {
            File localMusic = currentMusicFile();
            if (!openFloatImage()) {
                logJarvis("Para a imagem abrir no iniciar, toque em "
                        + "\u201CEscolher imagem flutuante\u201D e selecione a imagem uma vez, senhor.");
            }
            if (localMusic != null) {
                logJarvis("Iniciando a música, senhor.");
                playLocalMusic(localMusic);
            } else {
                logJarvis("Procurando a música no celular, senhor…");
                findMusicOnPhone();
            }
            return;
        }
        if (containsAny(n, "testar voz", "teste de voz", "testa a voz")) {
            speak("Olá, Igor. Jarvis online, pronto para ajudar, senhor.");
            return;
        }
        if (containsAny(n, "audio original", "ouvir o audio", "toca o audio")) {
            playOriginalAudio();
            return;
        }
        if (n.equals("ajuda") || n.contains("o que voce sabe fazer") || n.contains("comandos")) {
            speak("Posso mostrar o status da armadura, ativar o modo combate e o modo normal, "
                    + "iniciar sistemas, ligar o modo Natal, tocar a playlist de músicas de Natal que você escolher e pular para a próxima, "
                    + "tocar os sinos de Natal, "
                    + "dizer quantos dias faltam para o Natal, dizer as horas e a data, fazer contas, cronômetro e timer, "
                    + "criar lembretes, tocar música falando iniciar e abrir a imagem flutuante junto, "
                    + "mostrar e fechar a imagem, trocar a música do iniciar, abrir o Instagram, os Reels e o Direct, abrir o YouTube e outros apps, pesquisar no Google "
                    + "e responder perguntas usando a Wikipédia. É só falar, senhor.");
            return;
        }
        if (containsAny(n, "que horas", "hora agora", "horas sao")) {
            Calendar c = Calendar.getInstance();
            speak(String.format(PT_BR, "Agora são %d horas e %02d minutos, senhor.",
                    c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)));
            return;
        }
        if (containsAny(n, "que dia e hoje", "data de hoje", "dia de hoje", "que dia e")) {
            SimpleDateFormat fmt = new SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", PT_BR);
            speak("Hoje é " + fmt.format(new Date()) + ", senhor.");
            return;
        }
        if (containsAny(n, "seu nome", "quem e voce", "quem e o jarvis")) {
            speak("Eu sou o Jarvis, seu assistente de voz, senhor Igor.");
            return;
        }
        if (containsAny(n, "piada", "me faz rir")) {
            String[] jokes = {
                    "Por que o computador foi ao médico? Porque ele estava com vírus, senhor.",
                    "O que o zero disse para o oito? Belo cinto, senhor.",
                    "Por que o livro de matemática se suicidou? Porque tinha muitos problemas, senhor.",
                    "Qual é o cúmulo da rapidez? Dar a volta na mesa e pegar você mesmo, senhor."
            };
            speak(jokes[new Random().nextInt(jokes.length)]);
            return;
        }
        if (n.startsWith("obrigado") || n.startsWith("valeu")) {
            speak("De nada, senhor. Estou aqui para ajudar.");
            return;
        }
        if (n.equals("tchau") || n.contains("ate logo")) {
            speak("Até logo, senhor Igor.");
            return;
        }
        if (containsAny(n, "oi jarvis", "ola jarvis", "bom dia", "boa tarde", "boa noite")
                || n.equals("oi") || n.equals("ola")) {
            int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            String greeting = hour < 12 ? "Bom dia" : (hour < 18 ? "Boa tarde" : "Boa noite");
            speak(greeting + ", senhor Igor. Jarvis online e pronto para o que precisar.");
            return;
        }

        // Stopwatch
        if (n.contains("cronometro")) {
            if (containsAny(n, "parar", "pausar", "para")) {
                if (stopwatchRunning) {
                    stopwatchAccumulated += SystemClock.elapsedRealtime() - stopwatchStart;
                    stopwatchRunning = false;
                }
                speak("Cronômetro parado em " + spokenDuration(stopwatchAccumulated) + ", senhor.");
            } else if (containsAny(n, "zerar", "reiniciar", "resetar")) {
                stopwatchRunning = false;
                stopwatchAccumulated = 0;
                speak("Cronômetro zerado, senhor.");
            } else {
                stopwatchStart = SystemClock.elapsedRealtime();
                stopwatchRunning = true;
                speak("Cronômetro iniciado, senhor.");
            }
            updateClock();
            return;
        }

        // Timer: "timer de 5 minutos", "temporizador de 30 segundos"
        if (containsAny(n, "timer", "temporizador", "contagem regressiva")) {
            long ms = parseDurationMs(n);
            if (ms > 0) {
                startTimer(ms);
                speak("Timer de " + spokenDuration(ms) + " iniciado, senhor.");
            } else {
                speak("Diga assim, senhor: timer de cinco minutos.");
            }
            return;
        }

        // Reminders
        if (containsAny(n, "meus lembretes", "quais lembretes", "listar lembretes")) {
            List<String> reminders = loadReminders();
            if (reminders.isEmpty()) {
                speak("Você não tem lembretes salvos, senhor.");
            } else {
                StringBuilder sb = new StringBuilder("Seus lembretes, senhor: ");
                for (int i = 0; i < reminders.size(); i++) {
                    sb.append(i + 1).append(") ").append(reminderLabel(reminders.get(i))).append(". ");
                }
                speak(sb.toString());
            }
            return;
        }
        if (containsAny(n, "apaga os lembretes", "apagar lembretes", "limpar lembretes")) {
            prefs.edit().remove(KEY_REMINDERS).apply();
            refreshRemindersView();
            speak("Lembretes apagados, senhor.");
            return;
        }
        if (n.contains("lembra") || n.contains("lembrete")) {
            if (createReminder(text, n)) return;
            speak("Diga assim, senhor: me lembra de beber água daqui a dez minutos, "
                    + "ou me lembra de estudar às dezenove horas.");
            return;
        }

        // Open apps / sites
        if (n.startsWith("abre") || n.startsWith("abrir") || n.startsWith("abra")) {
            if (openTarget(n)) return;
        }

        // Web search
        if (n.startsWith("pesquisa") || n.startsWith("pesquisar") || n.startsWith("busca")
                || n.startsWith("buscar") || n.startsWith("procura")) {
            String query = text.replaceFirst("(?i)^(pesquisa|pesquisar|busca|buscar|procura|procurar)\\s+(no google\\s+)?(por\\s+)?", "");
            openUrl("https://www.google.com/search?q=" + urlEncode(query));
            speak("Pesquisando " + query + " no Google, senhor.");
            return;
        }

        // Calculator
        if (looksLikeCalculation(n)) {
            String result = calculate(n);
            if (result != null) {
                speak(result);
                return;
            }
        }

        // General question -> Wikipedia
        askWikipedia(text);
    }

    private boolean containsAny(String text, String... needles) {
        for (String needle : needles) {
            if (text.contains(needle)) return true;
        }
        return false;
    }

    private String spokenDuration(long ms) {
        long totalSeconds = Math.round(ms / 1000.0);
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        if (minutes > 0 && seconds > 0) {
            return minutes + (minutes == 1 ? " minuto e " : " minutos e ")
                    + seconds + (seconds == 1 ? " segundo" : " segundos");
        }
        if (minutes > 0) return minutes + (minutes == 1 ? " minuto" : " minutos");
        return seconds + (seconds == 1 ? " segundo" : " segundos");
    }

    private void startTimer(final long ms) {
        if (timerRunnable != null) handler.removeCallbacks(timerRunnable);
        timerRunnable = new Runnable() {
            @Override
            public void run() {
                try {
                    ToneGenerator tone = new ToneGenerator(AudioManager.STREAM_ALARM, 90);
                    tone.startTone(ToneGenerator.TONE_PROP_BEEP, 700);
                } catch (Exception ignored) {
                }
                Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (vibrator != null) vibrator.vibrate(600);
                speak("Tempo acabou, senhor.");
            }
        };
        handler.postDelayed(timerRunnable, ms);
    }

    // ---------------------------------------------------------- Reminders

    private List<String> loadReminders() {
        List<String> list = new ArrayList<String>();
        String saved = prefs.getString(KEY_REMINDERS, "");
        if (saved != null && !saved.isEmpty()) {
            for (String line : saved.split("\n")) {
                if (!line.trim().isEmpty()) list.add(line);
            }
        }
        return list;
    }

    private void saveReminder(long whenMs, String text) {
        List<String> list = loadReminders();
        list.add(whenMs + "|" + text.replace("\n", " "));
        StringBuilder sb = new StringBuilder();
        for (String item : list) {
            if (sb.length() > 0) sb.append("\n");
            sb.append(item);
        }
        prefs.edit().putString(KEY_REMINDERS, sb.toString()).apply();
        refreshRemindersView();
    }

    private String reminderLabel(String stored) {
        int sep = stored.indexOf('|');
        if (sep < 0) return stored;
        try {
            long when = Long.parseLong(stored.substring(0, sep));
            String text = stored.substring(sep + 1);
            SimpleDateFormat fmt = new SimpleDateFormat("dd/MM 'às' HH:mm", PT_BR);
            return text + " (" + fmt.format(new Date(when)) + ")";
        } catch (Exception e) {
            return stored;
        }
    }

    private void refreshRemindersView() {
        List<String> reminders = loadReminders();
        if (reminders.isEmpty()) {
            remindersView.setText("Nenhum lembrete ainda. Diga: “me lembra de beber água daqui a 10 minutos”.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (String reminder : reminders) {
            sb.append("• ").append(reminderLabel(reminder)).append("\n");
        }
        remindersView.setText(sb.toString().trim());
    }

    private boolean createReminder(String original, String n) {
        // Extract the reminder text after "lembra de" / "lembrete de"
        String reminderText = null;
        Matcher m = Pattern.compile("(?i)lembr\\w*\\s+(?:de\\s+)?(.+)").matcher(original);
        if (m.find()) reminderText = m.group(1).trim();
        if (reminderText == null || reminderText.isEmpty()) return false;

        long whenMs = -1;
        String spokenWhen = null;

        Matcher inMatcher = Pattern.compile("daqui a\\s+([a-z0-9]+)\\s+(segundo|minuto|hora)s?").matcher(n);
        if (inMatcher.find()) {
            long amount = parseNumber(inMatcher.group(1));
            if (amount > 0) {
                long unitMs = inMatcher.group(2).startsWith("segundo") ? 1000L
                        : inMatcher.group(2).startsWith("minuto") ? 60000L : 3600000L;
                whenMs = System.currentTimeMillis() + amount * unitMs;
                spokenWhen = "daqui a " + spokenDuration(amount * unitMs);
                reminderText = stripTimeSuffix(reminderText);
            }
        }

        if (whenMs < 0) {
            Matcher atMatcher = Pattern.compile("(?:as|às)\\s+(\\d{1,2})(?:[:h](\\d{2}))?").matcher(n);
            if (atMatcher.find()) {
                int hour = Integer.parseInt(atMatcher.group(1));
                int minute = atMatcher.group(2) == null ? 0 : Integer.parseInt(atMatcher.group(2));
                if (hour <= 23 && minute <= 59) {
                    Calendar c = Calendar.getInstance();
                    c.set(Calendar.HOUR_OF_DAY, hour);
                    c.set(Calendar.MINUTE, minute);
                    c.set(Calendar.SECOND, 0);
                    if (c.getTimeInMillis() <= System.currentTimeMillis()) {
                        c.add(Calendar.DAY_OF_YEAR, 1);
                    }
                    whenMs = c.getTimeInMillis();
                    spokenWhen = String.format(PT_BR, "às %d horas e %02d minutos", hour, minute);
                    reminderText = stripTimeSuffix(reminderText);
                }
            }
        }

        if (whenMs < 0 || reminderText.isEmpty()) return false;

        saveReminder(whenMs, reminderText);
        scheduleReminderNotification(whenMs, reminderText);
        speak("Lembrete criado, senhor: " + reminderText + ", " + spokenWhen + ".");
        return true;
    }

    private String stripTimeSuffix(String text) {
        String cleaned = text.replaceFirst("(?i)\\s+(daqui a|às|as)\\s+.+$", "").trim();
        return cleaned.isEmpty() ? text : cleaned;
    }

    private void scheduleReminderNotification(long whenMs, String text) {
        AlarmManager alarm = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarm == null) return;
        int id = (int) (whenMs % 100000) + 1000;
        Intent intent = new Intent(this, ReminderReceiver.class);
        intent.putExtra("text", "Lembrete: " + text);
        intent.putExtra("id", id);
        PendingIntent pending = PendingIntent.getBroadcast(
                this, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pending);
        } catch (Exception ignored) {
            alarm.set(AlarmManager.RTC_WAKEUP, whenMs, pending);
        }
    }

    private long parseDurationMs(String n) {
        Matcher m = Pattern.compile("([a-z0-9]+)\\s+(segundo|minuto|hora)s?").matcher(n);
        if (!m.find()) return -1;
        long amount = parseNumber(m.group(1));
        if (amount <= 0) return -1;
        if (m.group(2).startsWith("segundo")) return amount * 1000L;
        if (m.group(2).startsWith("minuto")) return amount * 60000L;
        return amount * 3600000L;
    }

    private long parseNumber(String token) {
        try {
            return Long.parseLong(token);
        } catch (NumberFormatException ignored) {
        }
        Map<String, Long> words = new HashMap<String, Long>();
        words.put("um", 1L); words.put("uma", 1L); words.put("dois", 2L);
        words.put("duas", 2L); words.put("tres", 3L); words.put("quatro", 4L);
        words.put("cinco", 5L); words.put("seis", 6L); words.put("sete", 7L);
        words.put("oito", 8L); words.put("nove", 9L); words.put("dez", 10L);
        words.put("onze", 11L); words.put("doze", 12L); words.put("quinze", 15L);
        words.put("vinte", 20L); words.put("trinta", 30L); words.put("quarenta", 40L);
        words.put("cinquenta", 50L); words.put("sessenta", 60L);
        Long value = words.get(token);
        return value == null ? -1 : value;
    }

    // -------------------------------------------------------------- Open

    private boolean openTarget(String n) {
        if (n.contains("direct") || n.contains("mensagens do instagram")) {
            openInstagramDirect();
            return true;
        }
        if (n.contains("reels")) {
            openInstagramReels();
            return true;
        }
        if (n.contains("instagram") || n.contains("insta")) {
            openInstagram();
            return true;
        }
        if (n.contains("youtube")) {
            openUrl("https://www.youtube.com");
            speak("Abrindo o YouTube, senhor.");
            return true;
        }
        if (n.contains("whatsapp")) {
            Intent intent = getPackageManager().getLaunchIntentForPackage("com.whatsapp");
            if (intent != null) {
                startActivity(intent);
            } else {
                openUrl("https://www.whatsapp.com");
            }
            speak("Abrindo o WhatsApp, senhor.");
            return true;
        }
        if (n.contains("play store") || n.contains("loja")) {
            openUrl("https://play.google.com/store");
            speak("Abrindo a Play Store, senhor.");
            return true;
        }
        if (n.contains("camera")) {
            Intent intent = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
            try {
                startActivity(intent);
                speak("Abrindo a câmera, senhor.");
            } catch (Exception e) {
                speak("Não achei a câmera neste celular, senhor.");
            }
            return true;
        }
        if (n.contains("configurac")) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
            speak("Abrindo as configurações, senhor.");
            return true;
        }
        if (n.contains("google") || n.contains("navegador") || n.contains("internet")) {
            openUrl("https://www.google.com");
            speak("Abrindo o Google, senhor.");
            return true;
        }
        if (n.contains("spotify")) {
            openUrl("https://open.spotify.com");
            speak("Abrindo o Spotify, senhor.");
            return true;
        }
        return false;
    }

    /** Finds a downloaded Jarvis MP3 on the phone so "iniciar" just works. */
    private void findMusicOnPhone() {
        String permission = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            pendingMusicSearch = true;
            setStatus("Permita o acesso às músicas para o Jarvis achar o MP3.");
            requestPermissions(new String[]{permission}, 43);
            return;
        }
        setStatus("Procurando a música no celular…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                Uri found = null;
                try {
                    android.database.Cursor cursor = getContentResolver().query(
                            android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            new String[]{android.provider.MediaStore.Audio.Media._ID,
                                    android.provider.MediaStore.Audio.Media.DISPLAY_NAME},
                            android.provider.MediaStore.Audio.Media.DISPLAY_NAME + " LIKE ? OR "
                                    + android.provider.MediaStore.Audio.Media.DISPLAY_NAME + " LIKE ? OR "
                                    + android.provider.MediaStore.Audio.Media.DISPLAY_NAME + " LIKE ?",
                            new String[]{"Take-on-Me%", "musica-nova%", "Passenger%"},
                            android.provider.MediaStore.Audio.Media.DATE_ADDED + " DESC");
                    if (cursor != null) {
                        if (cursor.moveToFirst()) {
                            long id = cursor.getLong(0);
                            found = android.content.ContentUris.withAppendedId(
                                    android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
                        }
                        cursor.close();
                    }
                } catch (Exception ignored) {
                }
                if (found == null) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            setStatus("Não achei o MP3 no celular. Escolha a música aqui:");
                            playMusicAfterPick = true;
                            pickMusicFile();
                        }
                    });
                    return;
                }
                try {
                    InputStream in = getContentResolver().openInputStream(found);
                    File out = new File(getFilesDir(), "musica-1.mp3");
                    FileOutputStream fos = new FileOutputStream(out);
                    byte[] buffer = new byte[16384];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        fos.write(buffer, 0, read);
                    }
                    fos.close();
                    in.close();
                    new File(getFilesDir(), "musica-local.mp3").delete();
                    prefs.edit().putInt("music_count", 1).putInt("music_index", 0).apply();
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            logJarvis("Música encontrada. Iniciando, senhor.");
                            playLocalMusic(out);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            setStatus("Achei a música, mas não consegui abrir. Escolha ela aqui:");
                            playMusicAfterPick = true;
                            pickMusicFile();
                        }
                    });
                }
            }
        }).start();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 43 && pendingMusicSearch) {
            pendingMusicSearch = false;
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                findMusicOnPhone();
            } else {
                setStatus("Sem permissão para achar a música. Escolha ela aqui:");
                playMusicAfterPick = true;
                pickMusicFile();
            }
        }
    }


    // ------------------------------------------- Imagem flutuante (v2.7)

    private File floatImageFile() {
        return new File(getFilesDir(), FLOAT_IMAGE_FILE);
    }

    private boolean hasFloatImage() {
        File f = floatImageFile();
        return f.exists() && f.length() > 0;
    }

    private void refreshFloatImageLabel() {
        if (floatImageViewLabel == null) return;
        String musicName = prefs.getString(KEY_START_MUSIC_NAME, "");
        floatImageViewLabel.setText(hasFloatImage()
                ? "🖼 Imagem flutuante pronta: fale \u201Ciniciar\u201D e ela abre grande "
                        + "enquanto a música toca."
                        + (musicName.isEmpty() ? "" : "\n🎵 Música do iniciar: " + musicName)
                : "🖼 Toque em \u201CEscolher imagem flutuante\u201D uma vez: depois, "
                        + "falar \u201Ciniciar\u201D abre a imagem e toca a música.");
    }

    /** Carrega a imagem salva (reduzida, para não pesar) e mostra a bolha. */
    private boolean loadFloatImage() {
        if (!hasFloatImage()) {
            if (floatBubbleView != null) floatBubbleView.setVisibility(View.GONE);
            refreshFloatImageLabel();
            return false;
        }
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(floatImageFile().getAbsolutePath(), bounds);
            int sample = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 900) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap bmp = BitmapFactory.decodeFile(floatImageFile().getAbsolutePath(), opts);
            if (bmp == null) return false;
            floatBitmap = bmp;
            if (floatBubbleView != null) {
                floatBubbleView.setImageBitmap(bmp);
                floatBubbleView.setVisibility(View.VISIBLE);
                floatBubbleView.bringToFront();
            }
            if (floatFullView != null) floatFullView.setImageBitmap(bmp);
            refreshFloatImageLabel();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean openFloatImage() {
        if (!hasFloatImage()) return false;
        if (floatBitmap == null && !loadFloatImage()) return false;
        if (floatOverlay != null) {
            floatOverlay.setVisibility(View.VISIBLE);
            floatOverlay.bringToFront();
        }
        return true;
    }

    private void closeFloatImage() {
        if (floatOverlay != null) floatOverlay.setVisibility(View.GONE);
        if (floatBubbleView != null && hasFloatImage()) {
            floatBubbleView.setVisibility(View.VISIBLE);
            floatBubbleView.bringToFront();
        }
    }

    @Override
    public void onBackPressed() {
        if (floatOverlay != null && floatOverlay.getVisibility() == View.VISIBLE) {
            closeFloatImage();
            return;
        }
        super.onBackPressed();
    }

    private void pickFloatImage() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES,
                    new String[]{"image/*", "application/octet-stream"});
            startActivityForResult(intent, REQ_PICK_FLOAT_IMAGE);
            setStatus("Escolha a imagem flutuante no celular, senhor.");
        } catch (Exception e) {
            toast("Não consegui abrir os arquivos do celular.");
        }
    }

    /** Troca a música do comando "iniciar" por uma única música escolhida. */
    private void pickSwapStartMusic() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES,
                    new String[]{"audio/*", "application/octet-stream"});
            startActivityForResult(intent, REQ_SWAP_START_MUSIC);
            setStatus("Escolha a nova música do iniciar, senhor.");
        } catch (Exception e) {
            toast("Não consegui abrir os arquivos do celular.");
        }
    }

    private void copyUriToFile(Uri uri, File out) throws IOException {
        InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) throw new IOException("sem entrada");
        File tmp = new File(out.getParentFile(), out.getName() + ".tmp");
        FileOutputStream fos = new FileOutputStream(tmp);
        byte[] buffer = new byte[16384];
        int read;
        while ((read = in.read(buffer)) != -1) {
            fos.write(buffer, 0, read);
        }
        fos.close();
        in.close();
        if (out.exists()) out.delete();
        if (!tmp.renameTo(out)) {
            tmp.delete();
            throw new IOException("não salvou");
        }
    }

    private void pickMusicFile() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES,
                    new String[]{"audio/*", "application/octet-stream"});
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(intent, 42);
            setStatus("Escolha uma ou várias músicas no celular, senhor.");
        } catch (Exception e) {
            toast("Não consegui abrir os arquivos do celular.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_FLOAT_IMAGE) {
            if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
            final Uri imageUri = data.getData();
            setStatus("Salvando a imagem flutuante no Jarvis…");
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        copyUriToFile(imageUri, floatImageFile());
                        prefs.edit().putString(KEY_FLOAT_IMAGE_NAME,
                                displayNameForUri(imageUri)).apply();
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (loadFloatImage()) {
                                    openFloatImage();
                                    logJarvis("🖼 Imagem flutuante pronta, senhor! Ela fica "
                                            + "salva só neste Jarvis. Feche no botão ✕; "
                                            + "depois, falar \u201Ciniciar\u201D abre a imagem "
                                            + "grande e toca a música.");
                                    setStatus("Imagem flutuante pronta. Fale \u201Ciniciar\u201D.");
                                    showArmorStatus(false);
                                } else {
                                    setStatus("Não consegui abrir essa imagem. "
                                            + "Tente outra imagem.");
                                }
                            }
                        });
                    } catch (final Exception e) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                setStatus("Não consegui salvar a imagem. Tente outro arquivo.");
                            }
                        });
                    }
                }
            }).start();
            return;
        }
        if (requestCode == REQ_SWAP_START_MUSIC) {
            if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
            final Uri musicUri = data.getData();
            setStatus("Trocando a música do iniciar…");
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        final String pickedName = displayNameForUri(musicUri);
                        File out = new File(getFilesDir(), "musica-1.mp3");
                        copyUriToFile(musicUri, out);
                        // apaga as músicas anteriores do "iniciar" (só fica a nova)
                        for (int i = 2; ; i++) {
                            File extra = new File(getFilesDir(), "musica-" + i + ".mp3");
                            if (!extra.exists()) break;
                            extra.delete();
                        }
                        new File(getFilesDir(), "musica-local.mp3").delete();
                        prefs.edit().putInt("music_count", 1).putInt("music_index", 0)
                                .putString(KEY_START_MUSIC_NAME, pickedName).apply();
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                refreshFloatImageLabel();
                                showArmorStatus(false);
                                logJarvis("🔁 Música do iniciar trocada, senhor: "
                                        + pickedName + ". Tocando agora! Depois é só "
                                        + "falar \u201Ciniciar\u201D.");
                                openFloatImage();
                                playLocalMusic(new File(getFilesDir(), "musica-1.mp3"));
                            }
                        });
                    } catch (final Exception e) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                setStatus("Não consegui trocar a música. Tente outro arquivo.");
                            }
                        });
                    }
                }
            }).start();
            return;
        }
        if (requestCode == REQ_PICK_XMAS_MUSIC) {
            final java.util.List<Uri> uris = new ArrayList<Uri>();
            if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                        uris.add(data.getClipData().getItemAt(i).getUri());
                    }
                } else if (data.getData() != null) {
                    uris.add(data.getData());
                }
            }
            if (uris.isEmpty()) return;
            setStatus("Salvando as músicas de Natal no Jarvis…");
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        // Adiciona à playlist existente (não apaga as anteriores)
                        final List<String> names = christmasPlaylistNames();
                        int firstChosenIndex = -1;
                        int added = 0;
                        int skipped = 0;
                        for (Uri uri : uris) {
                            String pickedName = displayNameForUri(uri);
                            int existing = -1;
                            for (int i = 0; i < names.size(); i++) {
                                if (names.get(i).equalsIgnoreCase(pickedName)) {
                                    existing = i;
                                    break;
                                }
                            }
                            if (existing >= 0) {
                                if (firstChosenIndex < 0) firstChosenIndex = existing;
                                skipped++;
                                continue;
                            }
                            InputStream in = getContentResolver().openInputStream(uri);
                            if (in == null) continue;
                            int newIndex = names.size();
                            File tmp = new File(christmasPlaylistDir(),
                                    "natal-" + (newIndex + 1) + ".mp3.tmp");
                            FileOutputStream fos = new FileOutputStream(tmp);
                            byte[] buffer = new byte[16384];
                            int read;
                            while ((read = in.read(buffer)) != -1) {
                                fos.write(buffer, 0, read);
                            }
                            fos.close();
                            in.close();
                            File out = christmasTrackFile(newIndex);
                            if (out.exists()) out.delete();
                            if (!tmp.renameTo(out)) {
                                tmp.delete();
                                continue;
                            }
                            names.add(pickedName);
                            if (firstChosenIndex < 0) firstChosenIndex = newIndex;
                            added++;
                        }
                        if (names.isEmpty()) throw new IOException("nenhuma música salva");
                        saveChristmasPlaylistNames(names);
                        final int playIndex = firstChosenIndex >= 0 ? firstChosenIndex : 0;
                        final int total = names.size();
                        final int addedCount = added;
                        final int skippedCount = skipped;
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                refreshChristmasMusicLabel();
                                showArmorStatus(false);
                                logJarvis("🎅 Playlist de Natal pronta, senhor: "
                                        + total + (total == 1 ? " música salva" : " músicas salvas")
                                        + (addedCount > 0
                                                ? " (" + addedCount + " nova(s) adicionada(s))"
                                                : "")
                                        + (skippedCount > 0
                                                ? " (" + skippedCount + " já estava(m) na playlist)"
                                                : "")
                                        + ". Tocando agora! Depois é só falar "
                                        + "\u201Cmúsica de natal\u201D.");
                                playChristmasTrack(playIndex);
                            }
                        });
                    } catch (final Exception e) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                setStatus("Não consegui salvar as músicas de Natal. "
                                        + "Tente outros arquivos.");
                            }
                        });
                    }
                }
            }).start();
            return;
        }
        if (requestCode != 42) return;
        final java.util.List<Uri> uris = new ArrayList<Uri>();
        if (resultCode == RESULT_OK && data != null) {
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                    uris.add(data.getClipData().getItemAt(i).getUri());
                }
            } else if (data.getData() != null) {
                uris.add(data.getData());
            }
        }
        if (uris.isEmpty()) {
            playMusicAfterPick = false;
            return;
        }
        setStatus("Salvando as músicas no Jarvis…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    int saved = 0;
                    for (Uri uri : uris) {
                        InputStream in = getContentResolver().openInputStream(uri);
                        if (in == null) continue;
                        File out = new File(getFilesDir(), "musica-" + (saved + 1) + ".mp3");
                        FileOutputStream fos = new FileOutputStream(out);
                        byte[] buffer = new byte[16384];
                        int read;
                        while ((read = in.read(buffer)) != -1) {
                            fos.write(buffer, 0, read);
                        }
                        fos.close();
                        in.close();
                        saved++;
                    }
                    if (saved == 0) throw new IOException("nenhuma música salva");
                    // remove leftovers from a previous, longer playlist
                    for (int i = saved + 1; ; i++) {
                        File extra = new File(getFilesDir(), "musica-" + i + ".mp3");
                        if (!extra.exists()) break;
                        extra.delete();
                    }
                    new File(getFilesDir(), "musica-local.mp3").delete();
                    prefs.edit().putInt("music_count", saved).putInt("music_index", 0).apply();
                    final int total = saved;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (playMusicAfterPick) {
                                playMusicAfterPick = false;
                                logJarvis("Iniciando a música, senhor.");
                                playLocalMusic(new File(getFilesDir(), "musica-1.mp3"));
                            } else {
                                speak(total == 1
                                        ? "Música salva, senhor. Fale iniciar para tocar."
                                        : total + " músicas salvas, senhor. Fale iniciar para tocar.");
                            }
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            setStatus("Não consegui salvar essa música. Tente outro arquivo.");
                        }
                    });
                }
            }
        }).start();
    }

    private File currentMusicFile() {
        int count = prefs.getInt("music_count", 0);
        if (count > 0) {
            int index = prefs.getInt("music_index", 0);
            if (index < 0 || index >= count) index = 0;
            File f = new File(getFilesDir(), "musica-" + (index + 1) + ".mp3");
            if (f.exists() && f.length() > 0) return f;
        }
        File legacy = new File(getFilesDir(), "musica-local.mp3");
        return (legacy.exists() && legacy.length() > 0) ? legacy : null;
    }

    private void playNextMusic() {
        int count = prefs.getInt("music_count", 0);
        if (count <= 1) {
            speak("Só há uma música salva, senhor. Toque em Escolher música para adicionar mais.");
            return;
        }
        int index = (prefs.getInt("music_index", 0) + 1) % count;
        prefs.edit().putInt("music_index", index).apply();
        logJarvis("Próxima música, senhor.");
        playLocalMusic(new File(getFilesDir(), "musica-" + (index + 1) + ".mp3"));
    }

    private void playLocalMusic(File file) {
        playLocalMusic(file, false);
    }

    private void playLocalMusic(File file, final boolean christmas) {
        speakSeq.incrementAndGet();
        stopPlayer();
        if (tts != null) tts.stop();
        try {
            player = new MediaPlayer();
            player.setDataSource(file.getAbsolutePath());
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mp) {
                    reactor.setMode(ReactorView.MODE_SPEAKING);
                    if (!christmas && christmasNowPlaying != null) {
                        christmasNowPlaying = null;
                        refreshChristmasMusicLabel();
                    }
                    setStatus(christmas
                            ? "🎅 Tocando: " + (christmasNowPlaying == null
                                    ? "música de Natal" : christmasNowPlaying)
                                    + ". Fale \u201Cpróxima música de natal\u201D ou "
                                    + "\u201Cparar música\u201D."
                            : "🎵 Tocando a música. Fale \u201Cparar música\u201D para parar.");
                    mp.start();
                }
            });
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    if (christmas && christmasPlaylistCount() > 0) {
                        // próxima da playlist de Natal (volta ao início no fim)
                        int count = christmasPlaylistNames().size();
                        int next = (prefs.getInt(KEY_XMAS_PLAYLIST_INDEX, 0) + 1) % count;
                        playChristmasTrack(next);
                    } else if (!christmas && prefs.getInt("music_count", 0) > 1) {
                        playNextMusic();
                    } else {
                        christmasNowPlaying = null;
                        refreshChristmasMusicLabel();
                        reactor.setMode(ReactorView.MODE_IDLE);
                        setStatus(christmas
                                ? "Música de Natal terminou, senhor. Feliz Natal! 🎄"
                                : "Música terminou, senhor.");
                    }
                }
            });
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer mp, int what, int extra) {
                    setStatus(christmas
                            ? "Não consegui tocar esse arquivo. Escolha a música de Natal de novo."
                            : "Não consegui tocar esse arquivo. Escolha a música de novo.");
                    return true;
                }
            });
            player.prepareAsync();
        } catch (Exception e) {
            setStatus(christmas
                    ? "Não consegui tocar esse arquivo. Escolha a música de Natal de novo."
                    : "Não consegui tocar esse arquivo. Escolha a música de novo.");
        }
    }

    // ---------------------------------------------------------- Instagram

    /** Abre o app do Instagram; sem o app instalado, abre instagram.com. */
    private void openInstagram() {
        boolean opened = false;
        try {
            Intent intent = getPackageManager()
                    .getLaunchIntentForPackage("com.instagram.android");
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                opened = true;
            }
        } catch (Exception ignored) {
        }
        if (!opened) {
            try {
                Intent web = new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.instagram.com/"));
                web.setPackage("com.instagram.android");
                startActivity(web);
                opened = true;
            } catch (Exception ignored) {
            }
        }
        if (!opened) {
            openUrl("https://www.instagram.com/");
        }
        logJarvis("Abrindo o Instagram, senhor. 📸");
        speak("Abrindo o Instagram, senhor.");
    }

    /**
     * Abre uma tela do Instagram por deep link (Reels/Direct) dentro do app;
     * se o app não aceitar ou não estiver instalado, abre a mesma página no
     * navegador. Nunca trava o Jarvis.
     */
    private void openInstagramPage(String path, String spoken) {
        String url = "https://www.instagram.com" + path;
        boolean opened = false;
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.setPackage("com.instagram.android");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            opened = true;
        } catch (Exception ignored) {
        }
        if (!opened) {
            openUrl(url);
        }
        logJarvis(spoken + " 📸");
        speak(spoken);
    }

    private void openInstagramReels() {
        openInstagramPage("/reels/", "Abrindo os Reels do Instagram, senhor.");
    }

    private void openInstagramDirect() {
        openInstagramPage("/direct/inbox/",
                "Abrindo as mensagens do Instagram, senhor.");
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            toast("Não consegui abrir esse link.");
        }
    }

    private String urlEncode(String text) {
        try {
            return URLEncoder.encode(text, "UTF-8");
        } catch (Exception e) {
            return text;
        }
    }

    // --------------------------------------------------------- Calculator

    private boolean looksLikeCalculation(String n) {
        if (n.contains("quanto e") || n.contains("quanto da") || n.contains("calcule")
                || n.contains("calcula")) {
            return n.matches(".*\\d.*");
        }
        return n.matches(".*\\d\\s*(\\+|-|x|\\*|/|mais|menos|vezes|dividido|%)\\s*\\d.*");
    }

    private String calculate(String n) {
        String expr = n.replaceAll(".*?(quanto e|quanto da|calcule|calcula)", "").trim();
        expr = expr.replace("?", "").trim();

        Matcher percent = Pattern.compile("([0-9]+(?:[.,][0-9]+)?)\\s*%\\s*de\\s*([0-9]+(?:[.,][0-9]+)?)")
                .matcher(expr);
        if (percent.find()) {
            double pct = parseDecimal(percent.group(1));
            double base = parseDecimal(percent.group(2));
            double result = base * pct / 100.0;
            return formatNumber(pct) + " por cento de " + formatNumber(base)
                    + " é " + formatNumber(result) + ", senhor.";
        }

        String cleaned = expr
                .replace("dividido por", "/")
                .replace("vezes", "*")
                .replace("mais", "+")
                .replace("menos", "-")
                .replace("x", "*")
                .replace(",", ".")
                .replaceAll("[^0-9+\\-*/(). ]", "")
                .trim();
        if (cleaned.isEmpty() || !cleaned.matches(".*\\d.*")) return null;
        try {
            double result = new ExpressionParser(cleaned).parse();
            if (Double.isNaN(result) || Double.isInfinite(result)) {
                return "Essa conta não tem resultado válido, senhor.";
            }
            return "O resultado é " + formatNumber(result) + ", senhor.";
        } catch (Exception e) {
            return null;
        }
    }

    private double parseDecimal(String text) {
        return Double.parseDouble(text.replace(",", "."));
    }

    private String formatNumber(double value) {
        if (value == Math.floor(value) && Math.abs(value) < 1e15) {
            return String.format(PT_BR, "%.0f", value);
        }
        String formatted = String.format(PT_BR, "%.4f", value);
        formatted = formatted.replaceAll("0+$", "").replaceAll(",$", "");
        return formatted;
    }

    private static class ExpressionParser {
        private final String text;
        private int pos = 0;

        ExpressionParser(String text) {
            this.text = text;
        }

        double parse() {
            double value = parseSum();
            skipSpaces();
            if (pos < text.length()) throw new IllegalArgumentException("sobrou texto");
            return value;
        }

        private void skipSpaces() {
            while (pos < text.length() && text.charAt(pos) == ' ') pos++;
        }

        private boolean eat(char expected) {
            skipSpaces();
            if (pos < text.length() && text.charAt(pos) == expected) {
                pos++;
                return true;
            }
            return false;
        }

        private double parseSum() {
            double value = parseProduct();
            while (true) {
                if (eat('+')) value += parseProduct();
                else if (eat('-')) value -= parseProduct();
                else return value;
            }
        }

        private double parseProduct() {
            double value = parseFactor();
            while (true) {
                if (eat('*')) value *= parseFactor();
                else if (eat('/')) value /= parseFactor();
                else return value;
            }
        }

        private double parseFactor() {
            if (eat('+')) return parseFactor();
            if (eat('-')) return -parseFactor();
            skipSpaces();
            if (eat('(')) {
                double value = parseSum();
                if (!eat(')')) throw new IllegalArgumentException("falta fecha parenteses");
                return value;
            }
            int start = pos;
            while (pos < text.length()
                    && (Character.isDigit(text.charAt(pos)) || text.charAt(pos) == '.')) {
                pos++;
            }
            if (start == pos) throw new IllegalArgumentException("numero esperado");
            return Double.parseDouble(text.substring(start, pos));
        }
    }

    // ---------------------------------------------------------- Wikipedia

    private void askWikipedia(final String question) {
        reactor.setMode(ReactorView.MODE_THINKING);
        setStatus("Procurando a resposta…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                String answer = null;
                try {
                    String searchTerms = question
                            .replaceFirst("(?i)^(jarvis[, ]*)?", "")
                            .replaceFirst("(?i)^(quem|o que|onde|quando|qual|quais|como)\\s+(é|e|foi|fica|era|são|sao)?\\s*", "")
                            .replace("?", "")
                            .trim();
                    if (searchTerms.isEmpty()) searchTerms = question;
                    String title = wikipediaSearch(searchTerms);
                    if (title != null) {
                        answer = wikipediaSummary(title);
                    }
                } catch (Exception ignored) {
                    answer = null;
                }
                final String finalAnswer = answer;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (finalAnswer != null && !finalAnswer.isEmpty()) {
                            speak(finalAnswer);
                        } else {
                            speak("Não achei uma resposta certa para isso, senhor. "
                                    + "Diga “pesquisar” e o assunto, que eu abro no Google. "
                                    + "Ou diga “ajuda” para ver o que eu sei fazer.");
                        }
                    }
                });
            }
        }).start();
    }

    private String httpGet(String url) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(20000);
        conn.setRequestProperty("User-Agent", "JarvisAndroid/1.0 (assistente pessoal)");
        conn.setRequestProperty("Accept", "application/json");
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            conn.disconnect();
            throw new IOException("HTTP " + code);
        }
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        conn.disconnect();
        return sb.toString();
    }

    private String wikipediaSearch(String terms) throws Exception {
        String url = "https://pt.wikipedia.org/w/api.php?action=query&list=search&format=json"
                + "&srlimit=1&srsearch=" + urlEncode(terms);
        JSONObject json = new JSONObject(httpGet(url));
        JSONArray results = json.getJSONObject("query").getJSONArray("search");
        if (results.length() == 0) return null;
        return results.getJSONObject(0).getString("title");
    }

    private String wikipediaSummary(String title) throws Exception {
        String url = "https://pt.wikipedia.org/api/rest_v1/page/summary/"
                + urlEncode(title.replace(" ", "_"));
        JSONObject json = new JSONObject(httpGet(url));
        String extract = json.optString("extract", "").trim();
        if (extract.isEmpty()) return null;
        // Keep the spoken answer short: first two sentences, capped.
        String[] sentences = extract.split("(?<=[.!?])\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < sentences.length && i < 2; i++) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(sentences[i]);
            if (sb.length() > 320) break;
        }
        String answer = sb.toString().trim();
        if (answer.length() > 420) answer = answer.substring(0, 420).trim() + "…";
        return answer + " Quer saber mais, senhor? Diga pesquisar " + title + ".";
    }
}
