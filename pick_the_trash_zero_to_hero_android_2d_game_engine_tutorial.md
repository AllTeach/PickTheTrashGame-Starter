# Zero to Hero: Building an Android 2D Game Engine from Scratch

## Step-by-Step Guide: *Pick The Trash*

This tutorial takes you from an **empty Android Studio project** to a complete, multi-threaded 2D Android game engine written in pure Java—no external game engines required.

By building the engine part by part, you will master:
* **2D Graphics:** `Canvas`, `Paint`, and `Bitmap` scaling.
* **Custom Rendering & Threading:** Why `SurfaceView` and a background `Thread` are essential, and how to safely lock/unlock the `Canvas`.
* **The 50 Hz Engine Tick:** Running `update()` $\rightarrow$ `draw()` $\rightarrow$ `sleep(20)` at 50 frames per second.
* **Clean Architecture:** Separating Android plumbing (`CustomView`, `MainActivity`) from game logic (`Game`, `Sprite`, `Bin`).
* **Real Screen Dimensions & Touch Input:** Measuring layouts properly and implementing smooth delta-dragging.
* **Cross-Thread UI Messaging:** Using `CountDownTimer` and `Handler` to communicate safely with `MainActivity`.
* **Sprite Animation (Cyclic Array):** Building an `AnimatedSprite` that cycles through a `Bitmap[]` array of postures (such as a flying bird flapping its wings or Pac-Man opening and closing its mouth).

---

## Stage 0: Project Setup

1. Open **Android Studio** and create a new **Empty Views Activity** project (Language: **Java**).
   * Name: `PickTheTrashGame`
   * Package: `com.example.pickthetrashgame`
2. Add two PNG images into `app/src/main/res/drawable/`:
   * `bin.png` (a trash bin)
   * `cigarette.png` (or any trash item)
3. Open `app/src/main/res/layout/activity_main.xml` and replace its contents with a single full-screen `FrameLayout` that will host our custom game surface:

```xml
<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/frmView"
    android:layout_width="match_parent"
    android:layout_height="match_parent" />
```

---

## Stage 1: Graphics Foundations — `Canvas`, `Paint`, and `Sprite`

### The Theory
* **`Canvas`** is not the physical screen—it is a 2D drawing API that writes pixels into a memory buffer. The origin `(0, 0)` is at the **top-left** corner; `x` grows right, `y` grows down.
* **`Paint`** stores styling properties (color, text size, stroke). Create `Paint` objects once as fields—never inside `draw()`, which runs 50 times per second.
* **`Sprite`** is our base class for every visual object in the game. It knows its position, size, image, how to draw itself onto a `Canvas`, and how to detect touches and collisions.

### Create `Sprite.java`
Right-click your package $\rightarrow$ **New $\rightarrow$ Java Class** $\rightarrow$ `Sprite`:

```java
package com.example.pickthetrashgame;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

public class Sprite {
    protected float x, y;
    protected float w, h;
    protected Bitmap pic;
    protected Paint fallbackPaint;

    public Sprite(float x, float y, float w, float h, Bitmap pic) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;

        // Scale the bitmap ONCE in the constructor (never inside draw()!)
        if (pic != null) {
            this.pic = Bitmap.createScaledBitmap(pic, (int) w, (int) h, false);
        }

        this.fallbackPaint = new Paint();
        this.fallbackPaint.setColor(Color.BLACK);
    }

    public void draw(Canvas canvas) {
        if (pic != null) {
            canvas.drawBitmap(pic, x, y, null);
        } else {
            // Fallback rectangle if no image is provided
            canvas.drawRect(x, y, x + w, y + h, fallbackPaint);
        }
    }

    // Point hit-test: is (px, py) inside this sprite?
    public boolean contains(float px, float py) {
        return px >= x && px <= x + w && py >= y && py <= y + h;
    }

    // AABB (Axis-Aligned Bounding Box) collision detection
    public boolean intersects(Sprite other) {
        return this.x < other.x + other.w &&
               this.x + this.w > other.x &&
               this.y < other.y + other.h &&
               this.y + this.h > other.y;
    }

    public float getX() { return x; }
    public float getY() { return y; }
    public float getW() { return w; }
    public float getH() { return h; }

    public void setLocation(float x, float y) {
        this.x = x;
        this.y = y;
    }
}
```

---

## Stage 2: Autonomous Motion — `Bin` (Inheritance)

### The Theory
A `Bin` *is a* `Sprite`, so it inherits position, size, drawing, and collision detection. On top of that, it adds **velocity** `(dx, dy)` and **wall-bouncing physics**. Notice that `Bin` knows *how* to move, but does not know *when* to move or anything about threads.

### Create `Bin.java`

```java
package com.example.pickthetrashgame;

import android.graphics.Bitmap;
import java.util.Random;

public class Bin extends Sprite {
    private float dx, dy;
    private final Random random = new Random();

    public Bin(float x, float y, float w, float h, Bitmap pic) {
        super(x, y, w, h, pic);
        initRandomDirection();
    }

    public void initRandomDirection() {
        // Pick a non-zero velocity between -10 and +10 pixels per tick
        do {
            dx = random.nextInt(21) - 10;
            dy = random.nextInt(21) - 10;
        } while (dx == 0 && dy == 0);
    }

    public void move(int wScreen, int hScreen) {
        x += dx;
        y += dy;

        // Bounce off left and right edges
        if (x <= 0) {
            x = 0;
            dx = -dx;
        } else if (x + w >= wScreen) {
            x = wScreen - w;
            dx = -dx;
        }

        // Bounce off top and bottom edges
        if (y <= 0) {
            y = 0;
            dy = -dy;
        } else if (y + h >= hScreen) {
            y = hScreen - h;
            dy = -dy;
        }
    }
}
```

---

## Stage 3: The Logical World — `Game.java`

### The Theory
Instead of dumping game rules into a `View`, we create a dedicated **`Game`** class.
* `Game` owns all logical entities (`bin`, `trash`), the `score`, and the drag state.
* **Delegated Updating:** On every engine tick, `CustomView` calls `game.update()`. `Game` then updates every moving object.
* **Canvas Propagation (Delegated Drawing):** Once `CustomView` locks the `Canvas`, it passes that `Canvas` to `game.draw(canvas)`. `Game` forwards it to `bin.draw(canvas)` and `trash.draw(canvas)`. No logical class ever locks a surface!

### Create `Game.java`

```java
package com.example.pickthetrashgame;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import java.util.Random;

public class Game {
    private final int wScreen, hScreen;
    private final Bin bin;
    private final Sprite trash;
    private final Random random = new Random();

    private int score = 0;
    private boolean catchFlag = false;
    private float oldX, oldY;

    public Game(Context context, int wScreen, int hScreen) {
        this.wScreen = wScreen;
        this.hScreen = hScreen;

        // Proportional sizing so the game scales on any phone
        float wb = wScreen / 8f;
        float hb = wb * 1.5f;
        float wt = wb / 2f;
        float ht = wt;

        Bitmap binPic = BitmapFactory.decodeResource(context.getResources(), R.drawable.bin);
        Bitmap trashPic = BitmapFactory.decodeResource(context.getResources(), R.drawable.cigarette);

        this.bin = new Bin(wScreen / 2f, hScreen / 2f, wb, hb, binPic);
        this.trash = new Sprite(100, 100, wt, ht, trashPic);
        respawnTrash();
    }

    // Called 50 times per second by the engine loop
    public void update() {
        bin.move(wScreen, hScreen);
    }

    // Receives the locked Canvas from CustomView and propagates it to all objects
    public void draw(Canvas canvas) {
        bin.draw(canvas);
        trash.draw(canvas);
    }

    // --- Touch & Dragging Logic ---

    public void checkInside(float ex, float ey) {
        if (trash.contains(ex, ey)) {
            catchFlag = true;
            oldX = ex;
            oldY = ey;
        }
    }

    public boolean isCaught() {
        return catchFlag;
    }

    // Delta-based dragging: moves the sprite smoothly without snapping its corner to the finger
    public void setNewTrashPosition(float ex, float ey) {
        float newX = trash.getX() + (ex - oldX);
        float newY = trash.getY() + (ey - oldY);
        trash.setLocation(newX, newY);
        oldX = ex;
        oldY = ey;
    }

    public void freeCatch() {
        catchFlag = false;
    }

    public void checkIntersection() {
        if (bin.intersects(trash)) {
            score++;
            bin.initRandomDirection();
            respawnTrash();
        }
    }

    private void respawnTrash() {
        int maxX = Math.max(1, (int) (wScreen - trash.getW()));
        int maxY = Math.max(1, (int) (hScreen - trash.getH()));
        trash.setLocation(random.nextInt(maxX), random.nextInt(maxY));
    }

    public int getScore() {
        return score;
    }

    public void resetGame() {
        score = 0;
        catchFlag = false;
        bin.initRandomDirection();
        respawnTrash();
    }
}
```

---

## Stage 4: `SurfaceView`, Background `Thread`, and the 50 Hz Engine Tick

### The Theory
* **Why `SurfaceView`?** A standard Android `View` draws on the Main (UI) Thread. For a 50 FPS game, drawing on the UI thread causes lag and freezes. `SurfaceView` provides a dedicated graphics surface (`SurfaceHolder`) that a **background `Thread`** can draw to directly.
* **The Safe Locking Protocol:**
  1. Verify `holder.getSurface().isValid()`.
  2. Lock the buffer: `Canvas canvas = holder.lockCanvas()`.
  3. Draw everything onto `canvas`.
  4. Release and display: `holder.unlockCanvasAndPost(canvas)` (inside `finally` so it never stays locked on an error).
* **The 50 Hz Engine Tick:** Sleeping `20` ms per loop cycle gives $\frac{1000\text{ ms}}{20\text{ ms}} = 50$ ticks per second.
* **`volatile boolean inGame`:** Because the UI thread stops the game while the background thread reads `inGame`, `volatile` guarantees immediate visibility across threads.

### Create `CustomView.java` (v1 — Playable Endless Engine)
At this stage, we omit the timer and `Handler` so you can focus purely on the rendering loop and touch controls.

```java
package com.example.pickthetrashgame;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

public class CustomView extends SurfaceView implements Runnable {
    private final SurfaceHolder holder;
    private final Game game;
    private final Paint hudPaint;

    private Thread gameThread;
    private volatile boolean inGame = true;

    public CustomView(Context context, int wScreen, int hScreen) {
        super(context);
        this.holder = getHolder();
        this.game = new Game(context, wScreen, hScreen);

        this.hudPaint = new Paint();
        this.hudPaint.setColor(Color.BLACK);
        this.hudPaint.setTextSize(64f);
        this.hudPaint.setAntiAlias(true);

        startLoop();
    }

    private void startLoop() {
        inGame = true;
        gameThread = new Thread(this);
        gameThread.start();
    }

    @Override
    public void run() {
        // The 50 Hz Engine Loop
        while (inGame) {
            game.update();   // 1. Update game logic
            drawSurface();   // 2. Lock canvas, draw frame, unlock & post

            try {
                Thread.sleep(20); // 3. ~50 ticks per second
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void drawSurface() {
        if (!holder.getSurface().isValid()) {
            return;
        }
        Canvas canvas = holder.lockCanvas();
        if (canvas == null) {
            return;
        }
        try {
            canvas.drawColor(Color.WHITE); // Clear previous frame
            game.draw(canvas);             // Propagate Canvas to all game objects
            drawHud(canvas);               // Draw score on top
        } finally {
            holder.unlockCanvasAndPost(canvas);
        }
    }

    private void drawHud(Canvas canvas) {
        canvas.drawText("Score: " + game.getScore(), 40, 80, hudPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!inGame) return false;

        float ex = event.getX();
        float ey = event.getY();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                game.checkInside(ex, ey);
                break;
            case MotionEvent.ACTION_MOVE:
                if (game.isCaught()) {
                    game.setNewTrashPosition(ex, ey);
                }
                break;
            case MotionEvent.ACTION_UP:
                game.freeCatch();
                game.checkIntersection();
                break;
        }
        return true;
    }
}
```

---

## Stage 5: Passing Real Dimensions from `MainActivity`

### The Theory
Inside `onCreate()`, Android has **not** measured the layout yet, so `frmView.getWidth()` returns `0`.
By overriding **`onWindowFocusChanged(boolean hasFocus)`**, we wait until Android finishes measuring the screen, then pass the exact width and height to `CustomView`.

### Update `MainActivity.java` (v1)

```java
package com.example.pickthetrashgame;

import android.os.Bundle;
import android.widget.FrameLayout;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private FrameLayout frmView;
    private CustomView cv;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        frmView = findViewById(R.id.frmView);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (cv == null && hasFocus) {
            int width = frmView.getWidth();
            int height = frmView.getHeight();
            cv = new CustomView(this, width, height);
            frmView.addView(cv);
        }
    }
}
```

> **Checkpoint:** Run the app now! You have a working, resolution-independent, 50 FPS endless game. Drag the trash into the bouncing bin and watch your score climb.

---

## Stage 6: Timer & Cross-Thread Communication (`CountDownTimer` + `Handler`)

### The Theory
Android forbids background threads from touching UI elements like `AlertDialog`. To show a "Game Over" dialog when a 10-second match ends:
1. `MainActivity` creates a **`Handler`** attached to the Main Thread (`Looper.getMainLooper()`).
2. `MainActivity` passes that `Handler` into `CustomView`.
3. `CustomView` runs a `CountDownTimer` for 10 seconds. When it finishes, it stops the engine loop (`inGame = false`), packs the final score into a `Message`, and sends it to `MainActivity` via `finishHandler.sendMessage(msg)`.

### Final `CustomView.java` (Adding Timer, `Handler`, and `newGame()`)

```java
package com.example.pickthetrashgame;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Message;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

public class CustomView extends SurfaceView implements Runnable {
    private static final long DURATION_MS = 10000;

    private final SurfaceHolder holder;
    private final Game game;
    private final Handler finishHandler;
    private final Paint hudPaint;

    private Thread gameThread;
    private CountDownTimer timer;
    private volatile boolean inGame = false;
    private volatile int secondsLeft = 10;

    public CustomView(Context context, int wScreen, int hScreen, Handler finishHandler) {
        super(context);
        this.holder = getHolder();
        this.game = new Game(context, wScreen, hScreen);
        this.finishHandler = finishHandler;

        this.hudPaint = new Paint();
        this.hudPaint.setColor(Color.BLACK);
        this.hudPaint.setTextSize(64f);
        this.hudPaint.setAntiAlias(true);

        newGame();
    }

    public void newGame() {
        game.resetGame();
        secondsLeft = (int) (DURATION_MS / 1000);
        inGame = true;

        gameThread = new Thread(this);
        gameThread.start();

        if (timer != null) {
            timer.cancel();
        }
        timer = new CountDownTimer(DURATION_MS, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                secondsLeft = (int) (millisUntilFinished / 1000);
            }

            @Override
            public void onFinish() {
                secondsLeft = 0;
                inGame = false;
                endGame();
            }
        }.start();
    }

    private void endGame() {
        Message msg = finishHandler.obtainMessage();
        msg.arg1 = game.getScore();
        finishHandler.sendMessage(msg);
    }

    @Override
    public void run() {
        while (inGame) {
            game.update();
            drawSurface();
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void drawSurface() {
        if (!holder.getSurface().isValid()) return;
        Canvas canvas = holder.lockCanvas();
        if (canvas == null) return;

        try {
            canvas.drawColor(Color.WHITE);
            game.draw(canvas);
            drawHud(canvas);
        } finally {
            holder.unlockCanvasAndPost(canvas);
        }
    }

    private void drawHud(Canvas canvas) {
        canvas.drawText("Score: " + game.getScore() + "   Time: " + secondsLeft, 40, 80, hudPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!inGame) return false;

        float ex = event.getX();
        float ey = event.getY();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                game.checkInside(ex, ey);
                break;
            case MotionEvent.ACTION_MOVE:
                if (game.isCaught()) {
                    game.setNewTrashPosition(ex, ey);
                }
                break;
            case MotionEvent.ACTION_UP:
                game.freeCatch();
                game.checkIntersection();
                break;
        }
        return true;
    }
}
```

### Final `MainActivity.java` (Adding `Handler` and Game Over Dialog)

```java
package com.example.pickthetrashgame;

import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private FrameLayout frmView;
    private CustomView cv;

    private final Handler gameEndHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(@NonNull Message msg) {
            int finalScore = msg.arg1;
            showFinishGameDialog(finalScore);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        frmView = findViewById(R.id.frmView);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (cv == null && hasFocus) {
            cv = new CustomView(this, frmView.getWidth(), frmView.getHeight(), gameEndHandler);
            frmView.addView(cv);
        }
    }

    private void showFinishGameDialog(int score) {
        new AlertDialog.Builder(this)
                .setTitle("Time's Up!")
                .setMessage("Final Score: " + score + "\nPlay again?")
                .setCancelable(false)
                .setPositiveButton("Yes", (dialog, which) -> cv.newGame())
                .setNegativeButton("No", (dialog, which) -> finish())
                .show();
    }
}
```

---

## Stage 7: Hero Level — Cyclic Array Animation (`AnimatedSprite`)

### The Theory: How 2D Games Animate Characters
Real 2D games don't draw a single static image—they flip rapidly through an **array of posture images** (`Bitmap[]`), just like a flipbook:
* **Flying Bird:** `[wings_up.png, wings_mid.png, wings_down.png, wings_mid.png]`
* **Pac-Man:** `[mouth_closed.png, mouth_half.png, mouth_open.png, mouth_half.png]`

To loop through the postures endlessly without going out of bounds, we treat the array as a **cyclic (circular) array** using the **modulo operator (`%`)**:

$$\text{currentFrame} = (\text{currentFrame} + 1) \bmod \text{frames.length}$$

This produces the sequence: `0 → 1 → 2 → 3 → 0 → 1 → ...`

### Throttling Animation Speed
Our engine ticks **50 times per second** (50 Hz). If we changed the bitmap on *every* tick, a 4-frame bird would flap 12.5 times per second and look like a blur!
By adding a `tickCounter` and `ticksPerFrame` (for example, `ticksPerFrame = 6`), the posture changes every 6 ticks ($\approx 8$ animation frames per second), giving smooth, natural motion.

### Create `AnimatedSprite.java`

```java
package com.example.pickthetrashgame;

import android.graphics.Bitmap;
import android.graphics.Canvas;

public class AnimatedSprite extends Sprite {
    private final Bitmap[] frames;
    private int currentFrame = 0;

    private int tickCounter = 0;
    private final int ticksPerFrame; // Controls animation speed
    private float dx;                // Optional horizontal movement

    public AnimatedSprite(float x, float y, float w, float h,
                          Bitmap[] rawFrames, int ticksPerFrame, float dx) {
        super(x, y, w, h, null);
        this.ticksPerFrame = Math.max(1, ticksPerFrame);
        this.dx = dx;

        // Pre-scale every frame ONCE in the constructor
        this.frames = new Bitmap[rawFrames.length];
        for (int i = 0; i < rawFrames.length; i++) {
            this.frames[i] = Bitmap.createScaledBitmap(rawFrames[i], (int) w, (int) h, false);
        }
    }

    // Called on every engine tick from Game.update()
    public void update(int wScreen) {
        // 1. Move horizontally and wrap around the screen
        x += dx;
        if (x > wScreen) {
            x = -w;
        } else if (x + w < 0) {
            x = wScreen;
        }

        // 2. Advance the cyclic array index every N ticks
        tickCounter++;
        if (tickCounter >= ticksPerFrame) {
            tickCounter = 0;
            currentFrame = (currentFrame + 1) % frames.length;
        }
    }

    @Override
    public void draw(Canvas canvas) {
        if (frames.length > 0 && frames[currentFrame] != null) {
            canvas.drawBitmap(frames[currentFrame], x, y, null);
        } else {
            super.draw(canvas);
        }
    }
}
```

### Wiring `AnimatedSprite` into `Game.java`
1. Add 3–4 posture images to `res/drawable/` (e.g., `bird_1.png`, `bird_2.png`, `bird_3.png` or `pacman_1.png`, `pacman_2.png`, `pacman_3.png`).
2. Add a field `private final AnimatedSprite bird;` to `Game.java`.
3. Initialize it in `Game`'s constructor:
```java
Bitmap[] birdFrames = new Bitmap[] {
    BitmapFactory.decodeResource(context.getResources(), R.drawable.bird_1),
    BitmapFactory.decodeResource(context.getResources(), R.drawable.bird_2),
    BitmapFactory.decodeResource(context.getResources(), R.drawable.bird_3)
};
this.bird = new AnimatedSprite(0, hScreen * 0.25f, wb, wb * 0.8f, birdFrames, 6, 5f);
```
4. Update and draw it inside `Game.java`:
```java
public void update() {
    bin.move(wScreen, hScreen);
    bird.update(wScreen); // Advances position + cyclic posture frame!
}

public void draw(Canvas canvas) {
    bin.draw(canvas);
    trash.draw(canvas);
    bird.draw(canvas);    // Draws frames[currentFrame]
}
```

---

## Final Student Assignment

Extend your working *Pick The Trash* engine with **your own cyclic-animated game object**:

1. **Design & Add Frames:** Create or find **at least 3–4 distinct posture images** (e.g., a flapping bird, a chomping Pac-Man, a spinning golden coin, or a walking robot) and place them in `res/drawable/`.
2. **Integrate `AnimatedSprite`:** Wire it into `Game.java` so it updates on every 50 Hz tick using the cyclic array formula `(currentFrame + 1) % frames.length` and draws via `game.draw(canvas)`.
3. **Add Gameplay Interaction (Choose One):**
   * **Obstacle Mode (Flapping Bird / Pac-Man):** If the player's dragged trash collides with your `AnimatedSprite` (`bird.intersects(trash)`), force the player to drop the trash (`freeCatch()`) and respawn it—or deduct 1 point!
   * **Bonus Mode (Spinning Coin / Golden Bottle):** If the player catches and drags the animated bonus item into the `Bin`, award **+3 bonus points**.
4. **Experiment:** Try changing `ticksPerFrame` from `1` to `6` to `15` and observe how the animation speed changes relative to the 50 Hz engine loop.