package com.royal.floatbubble;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import org.json.JSONObject;
import java.util.*;

public class GameActivity extends Activity {
    private GameView gameView;
    private int bestScore = 0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        gameView = new GameView(this);
        setContentView(gameView);
    }

    class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
        private Thread thread;
        private boolean running;
        private Paint p;
        private float dinoY = 0, velY = 0;
        private float gravity = 1900, jumpPower = 550;
        private int lives = 3;
        private float distance = 0;
        private float speed = 320;
        private List<RectF> cactuses = new ArrayList<>();
        private Random rnd = new Random();
        private float lastSpawn = 0;
        private float screenW, screenH;
        private float groundY;
        private boolean gameOver = false;
        private float dinoSize;

        public GameView(Context c) {
            super(c);
            getHolder().addCallback(this);
            p = new Paint();
            p.setAntiAlias(true);
            setFocusable(true);
        }

        @Override public void surfaceCreated(SurfaceHolder holder) {
            screenW = getWidth();
            screenH = getHeight();
            groundY = screenH * 0.75f;
            dinoSize = Math.min(screenW * 0.15f, screenH * 0.15f);
            running = true;
            thread = new Thread(this);
            thread.start();
        }

        @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) {}

        @Override public void surfaceDestroyed(SurfaceHolder h) { running = false; }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                if (gameOver) { restart(); return true; }
                if (dinoY == 0) velY = -jumpPower;
            }
            return true;
        }

        private void restart() {
            lives = 3; distance = 0; speed = 320; cactuses.clear();
            dinoY = 0; velY = 0; gameOver = false; lastSpawn = 0;
        }

        @Override public void run() {
            long last = System.currentTimeMillis();
            while (running) {
                long now = System.currentTimeMillis();
                float dt = Math.min((now - last) / 1000f, 0.04f);
                last = now;
                update(dt);
                draw();
                try { Thread.sleep(16); } catch (Exception ignored) {}
            }
        }

        private void update(float dt) {
            if (gameOver) return;
            distance += dt * 10 * (speed / 320f);
            speed = Math.min(320 + (distance / 100) * 30, 1120);
            if (velY != 0 || dinoY < 0) {
                velY += gravity * dt;
                dinoY += velY * dt;
                if (dinoY > 0) { dinoY = 0; velY = 0; }
            }
            for (int i = cactuses.size() - 1; i >= 0; i--) {
                RectF c = cactuses.get(i);
                c.offset(-speed * dt, 0);
                if (c.right < 0) cactuses.remove(i);
            }
            lastSpawn -= dt;
            if (lastSpawn <= 0) {
                lastSpawn = 1.5f + rnd.nextFloat() * 2f;
                float h = dinoSize * (0.8f + rnd.nextFloat() * 1.2f);
                RectF c = new RectF(screenW + 50, groundY - h, screenW + 50 + h * 0.5f, groundY);
                cactuses.add(c);
            }
            RectF dino = new RectF(screenW * 0.08f, groundY - dinoSize + dinoY,
                    screenW * 0.08f + dinoSize, groundY + dinoY);
            for (RectF c : cactuses) {
                if (RectF.intersects(dino, c)) {
                    cactuses.remove(c);
                    lives--;
                    if (lives <= 0) { gameOver = true; saveScore(); }
                    break;
                }
            }
        }

        private void draw() {
            Canvas cv = getHolder().lockCanvas();
            if (cv == null) return;
            cv.drawColor(Color.WHITE);
            p.setColor(Color.BLACK);
            cv.drawRect(0, groundY, screenW, groundY + 4, p);
            // ground dots
            p.setColor(Color.parseColor("#404040"));
            for (float x = -distance % 200; x < screenW; x += 200) {
                cv.drawRect(x, groundY + 20, x + 20, groundY + 24, p);
            }
            // dino
            p.setColor(Color.BLACK);
            cv.drawRect(screenW * 0.08f, groundY - dinoSize + dinoY,
                    screenW * 0.08f + dinoSize, groundY + dinoY, p);
            // eye
            p.setColor(Color.WHITE);
            cv.drawRect(screenW * 0.08f + dinoSize * 0.7f, groundY - dinoSize * 0.75f + dinoY,
                    screenW * 0.08f + dinoSize * 0.85f, groundY - dinoSize * 0.65f + dinoY, p);
            // cactuses
            p.setColor(Color.parseColor("#2a282f"));
            for (RectF c : cactuses) cv.drawRect(c, p);
            // lives
            p.setColor(Color.RED);
            for (int i = 0; i < lives; i++) {
                cv.drawCircle(30 + i * 40, 40, 12, p);
            }
            // score
            p.setColor(Color.BLACK);
            p.setTextSize(40);
            cv.drawText(String.format("%06d", (int) distance), screenW / 2 - 80, 60, p);
            p.setTextSize(20);
            cv.drawText("REC " + String.format("%06d", bestScore), screenW - 200, 40, p);
            if (gameOver) {
                p.setColor(Color.parseColor("#CC000000"));
                cv.drawRect(0, 0, screenW, screenH, p);
                p.setColor(Color.WHITE);
                p.setTextSize(60);
                cv.drawText("GAME OVER", screenW / 2 - 180, screenH / 2 - 30, p);
                p.setTextSize(30);
                cv.drawText("امتیاز: " + (int) distance, screenW / 2 - 100, screenH / 2 + 20, p);
                cv.drawText("برای شروع دوباره بزن", screenW / 2 - 170, screenH / 2 + 80, p);
            }
            getHolder().unlockCanvasAndPost(cv);
        }

        private void saveScore() {
            JSONObject body = new JSONObject();
            try {
                body.put("code", Prefs.getCode(getContext()));
                body.put("score", (int) distance);
                body.put("coins", (int) (distance / 50));
            } catch (Exception ignored) {}
            Api.post("dino_save_score", body, json -> {
                if (json != null && json.optBoolean("success")) {
                    bestScore = json.optInt("best_score", (int) distance);
                }
            });
        }
    }
}
