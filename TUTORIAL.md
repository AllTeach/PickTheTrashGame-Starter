# Build Pick the Trash: A Game Engine in Stages

This tutorial is for students using the **Pick the Trash — Student Starter** project. The starter is intentionally incomplete: it gives you a working Android project, image assets, and Java class outlines, but leaves the game engine for you to build.

Open the cloned starter repository in Android Studio and run it once. You should see a blank app. Work through the stages in order; after each stage, run the app or check the listed result before continuing. The starter contains `TODO Stage N` comments: these mark the methods or classes you will work on. Follow this tutorial beside the code, and remove a TODO only after you have implemented and checked that step. Code blocks labeled as fragments belong inside the named class or method; they are not always complete Java files.

## Before you begin: a few Java and Android words

- A **class** is a named kind of object, such as `Game` or `Sprite`. Its source code is in the matching `.java` file.
- A **field** is data stored by an object, such as `Game.score` or `Sprite.x`.
- A **method** is an action a class can perform, such as `Game.update()` or `Sprite.draw(canvas)`.
- An **argument** is information passed into a method. For example, `draw(Canvas canvas)` receives the canvas it should draw on.
- An **import** at the top of a Java file makes an Android or Java class available by its short name. If Android Studio says a class is unknown, check whether its import is missing.
- The **UI thread** is Android's main thread, which handles layout and dialogs. Long-running loops should not block it.
- The **render thread** is the background thread that repeatedly updates and draws the game.
- `volatile` lets another thread see the latest value of a simple field; it does not make a whole game object safe to edit from multiple threads.

You do not need to create a new Android project or copy the finished game. Edit the files in `app/src/main/java/com/example/pickthetrashgame/`; the image and layout files are already supplied.

### Where each stage goes

| Tutorial stage | Starter file and TODO |
| --- | --- |
| 1 | `MainActivity.java` — add `onWindowFocusChanged()` after `onCreate()` |
| 2 | `Sprite.java` — `TODO Stage 2` inside `draw()` |
| 3 | `CustomView.java` and `Game.java` — `TODO Stage 3` in their constructors; `Game.java` — `TODO Stage 3` in `draw()` |
| 4 | `CustomView.java` — `TODO Stage 4` in `drawSurface()`; add the surface callback methods described below |
| 5 | `CustomView.java` — `TODO Stage 5` in `run()` and `newGame()`; `Game.java` — `TODO Stage 5` in `update()`; `Bin.java` — `TODO Stage 5` in `move()` |
| 6 | `Sprite.java` — `TODO Stage 6` in `contains()` and `intersects()`; add touch handling to `CustomView` and game rules to `Game` |
| 7 | Extend `Sprite` or add a new `AnimatedSprite.java` class |
| 8 | Add countdown fields and drawing to `CustomView.java` |
| 9 | Add a `Handler` and result dialog to `MainActivity.java`; pass the handler to `CustomView` |

## What you will build

The final app will create a play area with a moving bin and draggable trash sprite. A game loop updates the logical objects about 50 times per second and draws them to a `SurfaceView`. Dropping the trash on the bin increases the score. A separate one-second countdown ends the game. An animated sprite exercise adds bitmap frames, and the final stage reports the score to the Activity so it can show a dialog on the UI thread.

## The main idea: separate state, rules, drawing, and Android UI

- **`Sprite` and `Bin`** represent logical objects: their position, size, image, and object-specific behavior.
- **`Game`** owns the objects and game rules: initialization, update, scoring, and collision decisions.
- **`CustomView`** connects Android to the game: it owns the `SurfaceView` drawing surface, render loop, and touch input.
- **`MainActivity`** owns Android UI: it hosts the view and, at the end, shows the result dialog.

A game object should not need to know which Activity displays it. `Game` decides what the game state is; `CustomView` asks the game to draw that state; `MainActivity` handles Android UI. This separation makes the engine easier to extend and test.

## Stage 1: Measure the play area and pass its dimensions

### Why dimensions come first

The game places objects using coordinates. Those coordinates must match the area being drawn into and the coordinates returned by touch events. The `FrameLayout` with ID `frmView` is the host for the game view. Its width and height are not reliable until Android has performed layout, so do not construct the game with dimensions read too early in `onCreate()`.

### What to implement

The starter's `MainActivity.java` currently has only a `TODO Stage 1` inside `onCreate()`; the `onWindowFocusChanged()` method shown below is not implemented yet. Add the method to `MainActivity`. Android calls it when the Activity's window gains or loses focus. When focus is gained, the layout has been measured, so `frmView.getWidth()` and `getHeight()` can be used to construct the game view:

```java
@Override
public void onWindowFocusChanged(boolean hasFocus) {
    super.onWindowFocusChanged(hasFocus);
    if (gameView == null && hasFocus) {
        float width = frmView.getWidth();
        float height = frmView.getHeight();
        gameView = new CustomView(this, width, height);
        frmView.addView(gameView);
    }
}
```

The `gameView == null` check means “only create the game view if it does not exist yet.” Android can call `onWindowFocusChanged()` more than once, for example when the app loses and regains focus. Without this check, you could add multiple game views. Use `gameView` because that field is already declared in the starter. Add this method after the closing brace of `onCreate()` and before the final brace of the `MainActivity` class; do not paste it inside `onCreate()`.

For this tutorial, use only the `onWindowFocusChanged()` approach shown above. Do not add the alternative `frmView.post(...)` approach as well. Pass the measured dimensions to the `Game` constructor from `CustomView`. Use the game area dimensions, not the physical device dimensions: the game must fit the view that actually hosts it. If the view can resize later, plan to handle a new size too.

**Checkpoint:** Log the measured width and height. Confirm neither is zero and that adding `CustomView` fills `frmView`.

## Stage 2: Draw a bitmap with `Sprite`

### What is a Canvas?

A `Canvas` is Android's drawing API. It provides commands such as `drawColor`, `drawRect`, `drawText`, and `drawBitmap`. It is not a bitmap and it is not the screen itself: it is the object you use to issue drawing commands to a drawing target.

A sprite stores its logical position `(x, y)`, size `(width, height)`, and image (`Bitmap`). In this project, `(x, y)` is the upper-left corner. Keep coordinates and dimensions in the same units Android uses for this view.

### What to implement

In this stage, implement `Sprite.draw(Canvas)` in `Sprite.java` (find the `TODO Stage 2` inside that method). The `Game` class will load an image and pass it to each sprite in Stage 3. Replace the TODO with a check for a bitmap, drawing it at the sprite's upper-left `(x, y)` position:

```java
if (bitmap != null) {
    canvas.drawBitmap(bitmap, x, y, null);
} else {
    canvas.drawRect(x, y, x + width, y + height, paint);
}
```

To make the rectangle fallback compile, add `import android.graphics.Paint;` at the top of `Sprite.java`, then add a field inside the `Sprite` class: `private final Paint paint = new Paint();`. A `Paint` describes drawing properties, such as color. You can set its color with `paint.setColor(Color.GRAY)` after importing `android.graphics.Color`. The bitmap will appear in Stage 4, when `CustomView` obtains a canvas and calls `game.draw(canvas)`.

This method only draws the current state. Do not move the sprite or advance an animation in `draw()`; game updates belong in `update()`.

**Checkpoint:** Confirm the method compiles and the placeholder rectangle appears when no bitmap is assigned. The game loads and assigns the actual bitmap in Stage 3; you will see it on screen after Stage 4.

## Stage 3: Let `Game` own logical objects

`Game` is the owner of game state. It should create the `Bin` and trash `Sprite`, store the play-area dimensions and score, and provide methods for initialization, updating, drawing, and rules. It should not show Android dialogs or acquire a `SurfaceHolder` canvas.

First open `CustomView.java` and replace the Stage 3 TODO in its constructor. `playAreaWidth` and `playAreaHeight` were saved from the constructor arguments, so pass those dimensions into the game:

```java
game = new Game(context, playAreaWidth, playAreaHeight);
```

Now open `Game.java` and replace the Stage 3 TODO in the `Game` constructor. Add `import android.graphics.Bitmap;` and `import android.graphics.BitmapFactory;` at the top. The starter already has fields for the play-area dimensions and the two game objects. Choose sizes from the available width (for example, bin width = one eighth of the play-area width; trash width = half the bin width).

Load the two supplied images with `BitmapFactory.decodeResource(context.getResources(), R.drawable.bin)` and `BitmapFactory.decodeResource(context.getResources(), R.drawable.cigarette)`. Check that neither result is `null`, then scale each image once using `Bitmap.createScaledBitmap(rawImage, pixelWidth, pixelHeight, true)`. `true` asks Android to smooth the scaled image. Pass the scaled images into the `Bin` and `Sprite` constructors. Do this setup once in the game constructor, not in `draw()` on every frame.

Choose positions so each whole sprite fits. For an object of size `spriteSize`, the largest valid top-left coordinate is `areaSize - spriteSize`. For example, if the play area is 400 pixels wide and the sprite is 50 pixels wide, its x coordinate must be between 0 and 350. Create a helper method in `Game`, such as `randomPosition(spriteSize, areaSize)`, that returns a random value between zero and `areaSize - spriteSize`. Only call it after confirming the area is larger than the sprite. Store the resulting `Bin` and `Sprite` in the existing `bin` and `trash` fields; `Game` owns these logical objects.

For the moving `Bin`, open `Bin.java` and add two fields to remember its speed: `private float dx;` and `private float dy;`. Give them small starting values in the constructor, such as `dx = 4; dy = 3;`. In the Stage 5 `move()` method, add `dx` to `x` and `dy` to `y`. If `x <= 0`, set `x = 0` and reverse direction with `dx = -dx`; if `x + width >= playAreaWidth`, set `x = playAreaWidth - width` and reverse `dx`. Apply the matching checks to `y` and `height` using `playAreaHeight` and `dy`. This is a simple bounce rule: the object changes direction when it reaches a play-area boundary. If you want the direction to be random, create a `Random` object and choose small positive or negative speeds; get the bin moving with fixed values first, then make it random as an extension.

The `Game.draw(Canvas)` method passes the same canvas to each drawable object. In `Game.java`, replace the Stage 3 TODO inside the existing `draw()` method with:

```java
public void draw(Canvas canvas) {
    bin.draw(canvas);
    trash.draw(canvas);
}
```

The canvas is a temporary drawing capability supplied by `CustomView`; `Game` and its objects use it only while that drawing call is active. Keep object state in the game objects, and keep decisions such as score changes in `Game`.

In `Game.update()`, tell each object to advance its logical state; for example, the bin's movement belongs to the bin, while `Game` decides which objects to update:

```java
public void update() {
    bin.move(playAreaWidth, playAreaHeight);
    trash.update();
}
```

If your trash is not animated yet, its `update()` can do nothing. Add that behavior in Stage 7.

**Checkpoint:** Initialize both objects inside the measured bounds. Check the calculated positions and sizes now; verify visually that the images fit once you add the locked-canvas draw path in Stage 4.

## Stage 4: Draw to `SurfaceView` safely

### What are `SurfaceView` and `SurfaceHolder`?

A regular Android `View` is normally drawn as part of the UI rendering process. A `SurfaceView` provides a separately managed drawing surface, which is useful for a continuously updating game that renders on its own thread. It does not make every game faster automatically; it gives this tutorial an explicit surface and a clear lock/draw/post lifecycle.

`SurfaceHolder` is the interface used to inspect and acquire that surface. The render thread should:

1. Confirm that the surface is valid.
2. Lock it to obtain a `Canvas` for one drawing pass.
3. Clear the old image, then pass the locked canvas to `Game.draw()` and each sprite.
4. Post and unlock it so Android can display the completed drawing.

In `CustomView.drawSurface()`, replace the Stage 4 TODO with this pattern. Add `import android.graphics.Color;` at the top of the file if needed:

The canvas is borrowed. Do not store it, pass it to another thread, or use it after posting. Always unlock a successfully acquired canvas, even if one of the drawing calls fails:

```java
private void drawSurface() {
    Canvas canvas = null;
    try {
        if (!holder.getSurface().isValid()) {
            return;
        }
        canvas = holder.lockCanvas();
        if (canvas == null) {
            return;
        }
        canvas.drawColor(Color.WHITE);
        game.draw(canvas);
    } finally {
        if (canvas != null) {
            holder.unlockCanvasAndPost(canvas);
        }
    }
}
```

The surface can become invalid after the check, so handle the result of `lockCanvas()` as well. The `finally` block runs on early returns and exceptions after acquisition. Do not assume `SurfaceHolder` locking protects `Game` fields; it protects access to the drawing surface.

### Surface lifecycle

The starter does not register for surface events yet. In `CustomView.java`, add `SurfaceHolder.Callback` to the `implements` list in the class declaration. For example:

```java
public class CustomView extends SurfaceView implements Runnable, SurfaceHolder.Callback {
```

In the constructor, immediately after `holder = getHolder();`, register this object to receive surface events:

```java
holder.addCallback(this);
```

Now add the three methods below inside the `CustomView` class (after the constructor, before the final class brace). Android calls them when the surface is created, resized, or destroyed:

```java
@Override
public void surfaceCreated(SurfaceHolder holder) {
    // Start the render thread here, if it is not already running.
}

@Override
public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
    // This starter does not need to do anything when the surface is resized.
}

@Override
public void surfaceDestroyed(SurfaceHolder holder) {
    // Stop the render thread here and wait for it to finish.
}
```

To start the thread, set `running = true`, create `renderThread = new Thread(this)`, and call `renderThread.start()`. Check `renderThread == null || !renderThread.isAlive()` first so you do not start two loops. To stop it, set `running = false`, call `renderThread.interrupt()` so a sleeping thread wakes up, then call `renderThread.join()` to wait for it to exit. `join()` can throw `InterruptedException`; catch it and restore this thread's interrupt status with `Thread.currentThread().interrupt()`. The surface can disappear independently of the Activity, so do not leave a worker thread drawing after `surfaceDestroyed()` returns.

In this design, the surface callback controls when the render thread exists. `newGame()` resets game state; it should not start a second thread. This prevents accidental duplicate render loops.

**Checkpoint:** Force an early return when the surface is invalid and confirm no unlock is attempted for a canvas you never locked. Then confirm every successful lock has exactly one matching unlock/post.

## Stage 5: Add the game tick and render thread

The **game tick** advances simulation state: for example, it moves the bin or advances an animation. The **render pass** displays the current state. They are often performed in sequence, but they are different jobs: drawing must not be responsible for updating the simulation.

In `CustomView.java`, replace the Stage 5 TODO in `run()`. `Runnable` is Java's interface for work that a `Thread` can run; Android calls `run()` on the background render thread. A target of 50 ticks per second gives a nominal interval of 20 milliseconds (`1 / 50` second). The loop below measures how long update and drawing took, then sleeps only for the remaining time. It assumes `game` has been created and the surface callback has set `running` to `true`:

```java
private static final long TICK_NANOS = 1_000_000_000L / 50;

@Override
public void run() {
    while (running) {
        long started = System.nanoTime();
        game.update();
        drawSurface();

        long remaining = TICK_NANOS - (System.nanoTime() - started);
        if (remaining > 0) {
            try {
                Thread.sleep(remaining / 1_000_000L,
                        (int) (remaining % 1_000_000L));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}
```

This is still approximate: OS scheduling and slow frames can delay the loop. If a tick takes longer than 20 ms, there is no remaining time to sleep. More advanced games use elapsed time or a fixed-step accumulator to keep simulation behavior consistent when frame timing varies.

The starter also has a `newGame()` TODO. The surface callbacks from Stage 4 own the render thread's start and stop; `newGame()` must not create another render thread. Add a `reset()` method to `Game` that sets the score to zero and gives the bin and trash new positions. At this stage, `newGame()` can call `game.reset()`. After Stage 6 adds the input queue, change it to queue the reset so the render thread remains the only thread that changes game objects; Stage 8 shows that version.

Make the render thread the owner of simulation updates. Android calls touch handlers on the UI thread, so do not let both threads freely change the same fields. In the touch stage, pass input as commands to be applied during `Game.update()`, or use a deliberate synchronization strategy. A `volatile` run flag can communicate whether the loop should continue; it does not make every game field thread-safe.

For Stage 5, put the loop code in the existing `run()` method and keep `drawSurface()` as a separate method. Do not paste the `run()` method inside `drawSurface()`. The surface callback starts this `run()` method on a new thread. `newGame()` resets the game; it does not create the render thread.

**Checkpoint:** Add a counter incremented by `Game.update()`. After about one second, expect roughly 50 updates, not exactly 50. Explain why sleeping 20 ms after doing 8 ms of work would produce a loop longer than 20 ms.

## Stage 6: Add touch and collision rules

`CustomView.onTouchEvent(MotionEvent)` receives coordinates in the view's space. Use the same coordinate system as your sprite positions. A typical drag has three phases:

- `ACTION_DOWN`: if the touch point is inside the trash sprite, start dragging and remember the touch position.
- `ACTION_MOVE`: while dragging, move the sprite by the difference between the current and previous touch positions.
- `ACTION_UP`: stop dragging and test for a collision.

Implement point containment in `Sprite.contains(touchX, touchY)` by checking whether the point lies between the sprite's left/right and top/bottom edges. Replace the Stage 6 TODO in `Sprite.java` with:

```java
return touchX >= x && touchX <= x + width
        && touchY >= y && touchY <= y + height;
```

Implement rectangular intersection in `Sprite.intersects(other)` with the axis-aligned bounding-box rule. The expressions compare the edges of the two rectangles; if there is overlap on both the horizontal and vertical axes, the sprites intersect:

```java
return x < other.x + other.width
        && x + width > other.x
        && y < other.y + other.height
        && y + height > other.y;
```

When the trash intersects the bin, let `Game` increase the score and place the objects again. Keep those game rules in `Game`; let `CustomView` translate Android touch events into game input.

For safe cross-thread input, capture the action and coordinates on the UI thread, put them in a thread-safe queue, and let the render thread apply queued input before calling `game.update()`. For example, a `ConcurrentLinkedQueue<Runnable>` can carry small actions:

```java
private final Queue<Runnable> inputQueue = new ConcurrentLinkedQueue<>();

@Override
public boolean onTouchEvent(MotionEvent event) {
    final int action = event.getActionMasked();
    final float x = event.getX();
    final float y = event.getY();
    inputQueue.offer(() -> {
        if (inGame) {
            game.handleTouch(action, x, y);
        }
    });
    return true;
}
```

At the start of each render-loop tick, drain the queue before updating and drawing:

```java
Runnable input;
while ((input = inputQueue.poll()) != null) {
    input.run();
}
game.update();
drawSurface();
```

Add a `handleTouch(int action, float x, float y)` method to `Game.java` and fields to remember whether the trash is being dragged and the previous pointer coordinates. On `ACTION_DOWN`, start dragging only if `trash.contains(x, y)` is true and save the touch coordinates. On `ACTION_MOVE`, if dragging, move the trash by the difference from the saved coordinates, then save the new coordinates. On `ACTION_UP`, stop dragging and test `bin.intersects(trash)`; if they overlap, increment the score and choose new positions. Treat `ACTION_CANCEL` as the end of a drag too. These touch commands are queued from the UI thread but applied by the render thread, so game objects stay owned by one thread. This gives one thread ownership of mutable game state. A synchronized `Game` API is another option for a small exercise, but it can make the UI wait while game state is locked. Import `Queue`, `ConcurrentLinkedQueue`, and the Android touch classes used by your view.

**Checkpoint:** Test dragging without a collision, then release the trash over the bin. Verify only a successful overlap changes the score. Confirm input changes are applied in the same thread that updates and draws game state, or document the synchronization rule you chose.

## Stage 7: Exercise — animate a sprite with bitmap frames

The starter does not include animation-frame images. Before coding, add at least two posture images to `app/src/main/res/drawable/` (for example, `walk_1.png` and `walk_2.png`). In Android resource names, use lowercase letters, numbers, and underscores. In `Game`, load both images the same way you loaded the bin and trash images, then pass the bitmap array to an `AnimatedSprite` or to a new constructor in `Sprite`.

Create `AnimatedSprite.java` in the same package as the other game classes, or extend `Sprite` in `Sprite.java`. If you create a new file, start it with `package com.example.pickthetrashgame;` and import `android.graphics.Bitmap` and `android.graphics.Canvas`. Add a constructor that accepts the frame array and passes the sprite position, size, and first frame to `super(...)`; reject a null or empty array before using its first element. Keep a `frameIndex` and a counter for ticks spent on the current frame. Advance that state in `update()`, not `draw()`:

```java
private Bitmap[] frames;
private int frameIndex;
private int ticksOnFrame;
private static final int TICKS_PER_FRAME = 5;

@Override
public void update() {
    if (frames == null || frames.length == 0) {
        return;
    }
    ticksOnFrame++;
    if (ticksOnFrame >= TICKS_PER_FRAME) {
        ticksOnFrame = 0;
        frameIndex = (frameIndex + 1) % frames.length;
    }
}

@Override
public void draw(Canvas canvas) {
    if (frames != null && frames.length > 0) {
        canvas.drawBitmap(frames[frameIndex], x, y, null);
    }
}
```

At a nominal 50 Hz tick, holding each image for five ticks produces about 10 animation frames per second. The modulo wraps the index back to zero after the last image. Prepare the images consistently so each frame has the intended size.

Wire the animated sprite's `update()` into `Game.update()`. Keep drawing read-only: if the renderer draws twice without a game update, the sprite should still show the same posture.

**Checkpoint:** Temporarily draw the same state several times and confirm the frame does not change. Then count update ticks and verify it advances once per five ticks.

## Stage 8: Add the one-second game countdown

The simulation tick and game duration solve different problems. The game loop updates movement many times per second; the countdown measures how many seconds remain in the round. Do not subtract one second on every 50 Hz update.

In `CustomView.java`, add these imports at the top if they are not already present: `android.os.CountDownTimer`, `android.graphics.Paint`, and `android.graphics.Color`. Add the timer fields inside the `CustomView` class near its other fields:

```java
private volatile int secondsLeft;
private volatile boolean inGame;
private CountDownTimer countDownTimer;
private final Paint textPaint = new Paint();
```

Create this method inside `CustomView`. `CountDownTimer` is an Android helper that calls `onTick()` approximately once each second and `onFinish()` when the duration ends. Since you call `newGame()` from the Activity, these timer callbacks run on the UI thread:

```java
private void startCountdown() {
    secondsLeft = 10;
    countDownTimer = new CountDownTimer(10_000, 1_000) {
        @Override
        public void onTick(long millisUntilFinished) {
            secondsLeft = (int) ((millisUntilFinished + 999) / 1_000);
        }

        @Override
        public void onFinish() {
            secondsLeft = 0;
            inGame = false;
            // Stage 9: send the final score to MainActivity.
        }
    }.start();
}
```

In the existing `newGame()` method, reset and start the round. Add `Game.reset()` in Stage 5 to set the score to zero and move both existing objects to new valid positions. Because the render thread owns the objects, send the reset as a command through the input queue from Stage 6 instead of changing `Game` fields directly from the UI thread:

```java
public void newGame() {
    if (countDownTimer != null) {
        countDownTimer.cancel();
    }
    inGame = false;
    inputQueue.offer(() -> {
        game.reset();
        inGame = true;
    });
    startCountdown();
}
```

The `Game.reset()` method is yours to add: set `score = 0` and choose new valid positions for both objects. The objects and their bitmaps already exist from the `Game` constructor; reset their positions rather than loading the images again. The input queue is declared in Stage 6. The render loop should always drain queued commands, even when `inGame` is false; the touch command itself should check `inGame` before changing the game.
The render thread should keep drawing after the timer ends so the final score remains visible, but stop changing the game state. Change the Stage 5 loop so it updates only while the game is active:

```java
if (inGame) {
    game.update();
}
drawSurface();
```

In Stage 6, ignore queued touch input while `inGame` is false. `volatile` lets the render thread see the latest `secondsLeft` and `inGame` values; it does not make other game data thread-safe.

To display score and time, add a call to `drawData(canvas)` in `drawSurface()`, immediately after `game.draw(canvas)`. Add this method inside `CustomView`:

```java
private void drawData(Canvas canvas) {
    textPaint.setColor(Color.BLUE);
    textPaint.setTextSize(playAreaHeight / 20f);
    canvas.drawText("Score: " + game.getScore(), 0,
            textPaint.getTextSize(), textPaint);
    canvas.drawText("Time: " + secondsLeft, playAreaWidth / 2,
            textPaint.getTextSize(), textPaint);
}
```

Cancel `countDownTimer` when the view or Activity is destroyed. One simple place is an `onDetachedFromWindow()` override inside `CustomView`:

```java
@Override
protected void onDetachedFromWindow() {
    if (countDownTimer != null) {
        countDownTimer.cancel();
    }
    super.onDetachedFromWindow();
}
```

The countdown is separate from the game loop: it does not replace the loop and it does not subtract one second per 50 Hz tick.

**Checkpoint:** Run a short round and verify the timer decreases once per second while the bin continues moving. When time reaches zero, the bin should stop moving, touch should stop changing the score, and the last score should remain drawn.

## Stage 9: Send the final score to the UI thread with `Handler`

The render thread must not create or show an `AlertDialog`. Android UI belongs on the main (UI) thread. A `Handler` is like a mailbox: a background task sends it a `Message`, and Android runs its `handleMessage()` method on the thread associated with that Handler. Using `Looper.getMainLooper()` explicitly chooses the UI thread.

One important detail in this project: `CountDownTimer` is created and started from the UI thread, so Android calls its `onFinish()` on the UI thread too. Sending the score through the Handler still teaches the message pattern used by the reference project, but in this exact timer setup the Handler is not needed just to switch threads. If game completion is later detected on the render thread instead, the Handler becomes necessary to safely ask the Activity to show the dialog.

In `MainActivity.java`, add imports for `Handler`, `Looper`, and `Message`. Add a `Handler` field next to the existing `frmView` and `gameView` fields. Keep the existing `onCreate()` method; do not add a second one. After the existing `frmView = findViewById(R.id.frmView);` line, create the handler on the main Looper:

```java
gameEndHandler = new Handler(Looper.getMainLooper()) {
    @Override
    public void handleMessage(Message message) {
        int finalScore = message.arg1;
        showFinishedDialog(finalScore);
    }
};
```

Now connect the handler to the view. In `CustomView.java`, add imports for `android.os.Handler` and `android.os.Message`, add a `Handler finishHandler` field, and change the constructor to accept a fourth argument: `CustomView(Context context, float width, float height, Handler handler)`. Save it with `finishHandler = handler;`. Then update the `new CustomView(...)` call in `MainActivity.onWindowFocusChanged()` to pass `gameEndHandler` as the fourth argument. This changes the Stage 1 line from `new CustomView(this, width, height)` to `new CustomView(this, width, height, gameEndHandler)`.

In `Game.java`, make the score field `private volatile int score;`. The render thread changes the score and the UI-thread timer reads it at game over; `volatile` makes that latest integer value visible to both threads. Keep other game state owned by the render thread.

When the timer expires in `CustomView.startCountdown()`, send a message rather than showing UI:

```java
Message message = finishHandler.obtainMessage();
message.arg1 = game.getScore();
finishHandler.sendMessage(message);
```

When you first create the `CustomView` in `onWindowFocusChanged()`, start the first round after adding it:

```java
frmView.addView(gameView);
gameView.newGame();
```

Add this method to `MainActivity.java` to show the dialog. Add `import android.app.AlertDialog;` at the top. Put this method inside `MainActivity`, outside `onCreate()`:

```java
private void showFinishedDialog(int score) {
    new AlertDialog.Builder(this)
            .setMessage("Your score is " + score + ". Play again?")
            .setCancelable(false)
            .setPositiveButton("Yes", (dialog, which) -> gameView.newGame())
            .setNegativeButton("No", (dialog, which) -> finish())
            .show();
}
```

The Handler runs `showFinishedDialog()` on the UI thread, so it is safe to create and show the dialog there. Choosing Yes calls `newGame()` on the UI thread; that method queues the reset so the render thread still owns game state. Cancel the countdown and stop/join the render thread when the view or Activity is destroyed; do not leave background work drawing to a dead surface.

**Final checkpoint:** Trace the score from `Game`, through the message, to the dialog. Run a complete round, verify the dialog appears on the UI thread, and use its restart action to begin a clean new round.

## Before you finish

- The Activity measures the host view and passes its dimensions into the game.
- `Game` owns logical objects and game rules; sprites draw the state they are given.
- Each successful surface lock is matched by one post/unlock, even if drawing fails.
- The render thread respects surface and Activity lifecycle, and shared game state has a clear thread-ownership strategy.
- The nominal 50 Hz simulation tick, animation rate, and one-second countdown are kept distinct.
- Game completion reaches the UI thread before any dialog is shown.