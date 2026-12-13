package com.hazem7deu.germansite;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.os.SystemClock;
import android.webkit.WebView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Runs on an emulator with the network switched off. It checks the three things that matter:
 * the page opens from the APK, his lessons are there and reachable, and a recording plays
 * (the audio element the page itself creates moves its currentTime forward).
 */
@RunWith(AndroidJUnit4.class)
public class OfflineSmokeTest {

    private static String eval(WebView webView, String js) throws Exception {
        final CountDownLatch latch = new CountDownLatch(1);
        final AtomicReference<String> out = new AtomicReference<String>("");
        boolean posted = webView.post(new Runnable() {
            @Override
            public void run() {
                webView.evaluateJavascript(js, value -> {
                    out.set(value == null ? "" : value);
                    latch.countDown();
                });
            }
        });
        assertTrue("could not reach the WebView UI thread", posted);
        assertTrue("JS evaluation timed out", latch.await(30, TimeUnit.SECONDS));
        return out.get();
    }

    private static String stripQuotes(String s) {
        s = s.trim();
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
            s = s.substring(1, s.length() - 1);
        }
        return s;
    }

    private static int evalInt(WebView webView, String js) throws Exception {
        try {
            return Integer.parseInt(stripQuotes(eval(webView, js)));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static double evalDouble(WebView webView, String js) throws Exception {
        try {
            return Double.parseDouble(stripQuotes(eval(webView, js)));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void screenshot(String name) {
        try {
            Bitmap bitmap = InstrumentationRegistry.getInstrumentation()
                    .getUiAutomation().takeScreenshot();
            if (bitmap == null) {
                return;
            }
            File dir = InstrumentationRegistry.getInstrumentation()
                    .getTargetContext().getFilesDir();
            if (dir == null) {
                return;
            }
            FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
        } catch (Exception e) {
            // evidence only, never fails the test
            System.out.println("screenshot " + name + " failed: " + e);
        }
    }

    @Test
    public void offlinePageRendersAndPlaysRecording() throws Exception {
        ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class);
        final AtomicReference<MainActivity> ref = new AtomicReference<MainActivity>();
        scenario.onActivity(activity -> ref.set(activity));
        MainActivity activity = ref.get();
        assertNotNull(activity);
        WebView webView = activity.getWebView();
        assertNotNull(webView);

        // 1. the page opens from the APK and renders his sentence tables
        int rows = -1;
        for (int i = 0; i < 60 && rows < 100; i++) {
            SystemClock.sleep(500);
            rows = evalInt(webView, "document.querySelectorAll('.list .s').length");
        }
        assertTrue("sentence rows rendered, got " + rows, rows > 500);

        String origin = stripQuotes(eval(webView, "location.origin"));
        assertEquals("https://appassets.androidplatform.net", origin);

        String title = stripQuotes(eval(webView, "document.title"));
        assertTrue("title was: " + title, title.contains("التعارف"));

        int cards = evalInt(webView, "document.querySelectorAll('.h-card').length");
        assertTrue("topic cards, got " + cards, cards >= 1);
        screenshot("app-01-start");

        // 2. tapping the topic really opens the lesson view
        int opened = evalInt(webView, "(function(){var b=document.getElementById('openlesson');"
                + "if(!b)return 0;b.click();return 1;})()");
        assertEquals("topic card found and pressed", 1, opened);
        double firstRowHeight = 0;
        for (int i = 0; i < 40 && firstRowHeight <= 0; i++) {
            SystemClock.sleep(250);
            firstRowHeight = evalDouble(webView,
                    "document.getElementById('s1').getBoundingClientRect().height");
        }
        assertTrue("first lesson row visible, height " + firstRowHeight, firstRowHeight > 10);
        assertEquals("home view hidden after opening the topic", "true",
                stripQuotes(eval(webView, "String(document.getElementById('home').hidden)")));

        eval(webView, "(function(){var el=document.getElementById('s1');"
                + "if(el)el.scrollIntoView({block:'center'});return 1;})()");
        SystemClock.sleep(1500);
        screenshot("app-02-lessons");

        // 3. the real play button of the first row plays a bundled recording
        eval(webView, "(function(){window.__probe=[];var O=window.Audio;"
                + "window.Audio=function(){var el=new O(arguments[0]);window.__probe.push(el);return el;};"
                + "window.Audio.prototype=O.prototype;return 1;})()");
        int clicked = evalInt(webView, "(function(){var b=document.querySelector('#s1 button[data-clip=s1-m]');"
                + "if(!b)return 0;b.click();return 1;})()");
        assertEquals("play button found and pressed", 1, clicked);

        double currentTime = 0, duration = 0;
        int errorCode = -1, paused = 1;
        for (int i = 0; i < 40; i++) {
            SystemClock.sleep(200);
            String raw = stripQuotes(eval(webView, "(function(){var a=window.__probe[window.__probe.length-1];"
                    + "if(!a)return '-1|-1|-1|1';return a.currentTime+'|'+(a.duration||0)+'|'"
                    + "+(a.error?a.error.code:0)+'|'+(a.paused?1:0);})()"));
            String[] parts = raw.split("\\|");
            if (parts.length == 4) {
                currentTime = Double.parseDouble(parts[0]);
                duration = Double.parseDouble(parts[1]);
                errorCode = Integer.parseInt(parts[2]);
                paused = Integer.parseInt(parts[3]);
            }
            if (currentTime > 0.1) {
                break;
            }
        }
        assertEquals("media error code", 0, errorCode);
        assertTrue("audio duration, got " + duration, duration > 0.2);
        assertTrue("audio currentTime advanced, got " + currentTime, currentTime > 0.1);
        assertEquals("audio element was playing", 0, paused);
        screenshot("app-03-playing");

        scenario.close();
    }
}
