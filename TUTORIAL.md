# Build Pick the Trash: A Game Engine in Stages

This tutorial is for students using the **Pick the Trash — Student Starter** project. The starter is intentionally incomplete: it gives you a working Android project, image assets, and Java class outlines, but leaves the game engine for you to build.

Open `student-starter` in Android Studio and run it once. You should see an empty play area. Work through the stages in order. After each stage, run the app or test the behavior before continuing. Code samples below show one possible implementation; adapt them to the starter's TODOs and keep your class responsibilities clear.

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

The starter's `MainActivity.java` currently has only a `TODO Stage 1` inside `onCreate()`; neither approach below is implemented yet. In the finished reference project, the Activity does this from `onWindowFocusChanged()`: when the window has focus and the game view has not been created, it reads the already-laid-out `frmView` dimensions, constructs the custom view, and adds it. To follow that existing project pattern, implement:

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

The `gameView == null` check prevents adding another game view if Android calls this method again when focus changes. The reference source calls the field `cv`; the starter calls it `gameView`.

Posting a runnable with `frmView.post(...)` is an alternative way to defer setup until after the current UI work; it is not code already in either project. If you choose that approach, ensure it runs after measurement and guard against creating the game view more than once. Whichever approach you use, pass the measured dimensions to the `Game` constructor from `CustomView`. Use the game area dimensions, not the physical device dimensions: the game must fit the view that actually hosts it. If the view can resize later, plan to handle a new size too.

**Checkpoint:** Log the measured width and height. Confirm neither is zero and that adding `CustomView` fills `frmView`.

## Stage 2: Draw a bitmap with `Sprite`

### What is a Canvas?

A `Canvas` is Android's drawing API. It provides commands such as `drawColor`, `drawRect`, `drawText`, and `drawBitmap`. It is not a bitmap and it is not the screen itself: it is the object you use to issue drawing commands to a drawing target.

A sprite stores its logical position `(x, y)`, size `(width, height)`, and image (`Bitmap`). In this project, `(x, y)` is the upper-left corner. Keep coordinates and dimensions in the same units Android uses for this view.

### What to implement

In `Game`, load the provided images from resources with `BitmapFactory.decodeResource`. Scale each image once to the sprite's intended dimensions, then pass it into the `Sprite` or `Bin` constructor. For example:

```java
Bitmap rawBin = BitmapFactory.decodeResource(context.getResources(), R.drawable.bin);
Bitmap scaledBin = Bitmap.createScaledBitmap(
        rawBin, (int) binWidth, (int) binHeight, true);
```

Check that the decoded bitmap is not null and that the measured/scaled width and height are positive. Do this asset loading once when the game is initialized, not inside `draw()` on every frame. In `Sprite.draw(Canvas)`, draw the bitmap at its current position:

```java
canvas.drawBitmap(bitmap, x, y, null);
```

For a useful development fallback, draw a rectangle when the bitmap is `null`:

```java
if (bitmap != null) {
    canvas.drawBitmap(bitmap, x, y, null);
} else {
    canvas.drawRect(x, y, x + width, y + height, paint);
}
```

Create `Paint` objects once where practical rather than allocating them every draw. Do not change `x`, `y`, or animation state in `draw()`: drawing should display the current state only.

**Checkpoint:** Check the sprite position, size, and loaded bitmap. You will verify it on screen when `CustomView` gets a locked canvas in Stage 4.

## Stage 3: Let `Game` own logical objects

`Game` is the owner of game state. It should create the `Bin` and trash `Sprite`, store the play-area dimensions and score, and provide methods for initialization, updating, drawing, and rules. It should not show Android dialogs or acquire a `SurfaceHolder` canvas.

In the constructor, load the images and create your objects. Use the play-area dimensions to choose sizes and positions. For a sprite of size `spriteSize`, a random coordinate should be chosen so the whole sprite stays inside the area: the largest valid top-left coordinate is `areaSize - spriteSize`. Guard against a non-positive range before using `Random.nextInt()`.

For the moving `Bin`, store a horizontal and vertical velocity (`dx`, `dy`). During `Bin.move()`, add the velocity to its position. If it reaches the left or right edge, keep it within the horizontal bounds and reverse `dx`; do the equivalent for the top and bottom edges with `dy`. This is a simple bounce rule: the object changes direction at the play-area boundary.

The `Game.draw(Canvas)` method passes the same canvas to each drawable object:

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

The surface can be created and destroyed independently of the Activity. Register a `SurfaceHolder.Callback` in `CustomView`. Start the render thread when the surface is created; when it is destroyed, stop the loop and wait for the thread to finish before allowing the surface to disappear. Avoid starting a second render thread if one is already running. Also stop work when the view/Activity is being destroyed.

**Checkpoint:** Force an early return when the surface is invalid and confirm no unlock is attempted for a canvas you never locked. Then confirm every successful lock has exactly one matching unlock/post.

## Stage 5: Add the game tick and render thread

The **game tick** advances simulation state: for example, it moves the bin or advances an animation. The **render pass** displays the current state. They are often performed in sequence, but they are different jobs: drawing must not be responsible for updating the simulation.

Use the background thread represented by `CustomView implements Runnable`. A target of 50 ticks per second gives a nominal interval of 20 milliseconds (`1 / 50` second). A simple loop should measure how long update and drawing took, then sleep only for the remaining time:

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

Make the render thread the owner of simulation updates. Android calls touch handlers on the UI thread, so do not let both threads freely change the same fields. In the touch stage, pass input as commands to be applied during `Game.update()`, or use a deliberate synchronization strategy. A `volatile` run flag can communicate whether the loop should continue; it does not make every game field thread-safe.

**Checkpoint:** Add a counter incremented by `Game.update()`. After about one second, expect roughly 50 updates, not exactly 50. Explain why sleeping 20 ms after doing 8 ms of work would produce a loop longer than 20 ms.

## Stage 6: Add touch and collision rules

`CustomView.onTouchEvent(MotionEvent)` receives coordinates in the view's space. Use the same coordinate system as your sprite positions. A typical drag has three phases:

- `ACTION_DOWN`: if the touch point is inside the trash sprite, start dragging and remember the touch position.
- `ACTION_MOVE`: while dragging, move the sprite by the difference between the current and previous touch positions.
- `ACTION_UP`: stop dragging and test for a collision.

Implement point containment in `Sprite.contains(x, y)` by checking whether the point lies between the sprite's left/right and top/bottom edges. Implement rectangular intersection in `Sprite.intersects(other)` with the axis-aligned bounding-box rule:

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
    inputQueue.offer(() -> game.handleTouch(action, x, y));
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

Implement `Game.handleTouch(...)` to start a drag when `trash.contains(x, y)`, move the trash by the pointer delta during `ACTION_MOVE`, and on `ACTION_UP` stop dragging and test `bin.intersects(trash)`. Treat `ACTION_CANCEL` as the end of a drag too. This gives one thread ownership of mutable game state. A synchronized `Game` API is another option for a small exercise, but it can make the UI wait while game state is locked. Import `Queue`, `ConcurrentLinkedQueue`, and the Android touch classes used by your view.

**Checkpoint:** Test dragging without a collision, then release the trash over the bin. Verify only a successful overlap changes the score. Confirm input changes are applied in the same thread that updates and draws game state, or document the synchronization rule you chose.

## Stage 7: Exercise — animate a sprite with bitmap frames

Create an `AnimatedSprite` or extend `Sprite` with an array of bitmaps showing different postures. Keep a `frameIndex` and a counter for ticks spent on the current frame. Advance that state in `update()`, not `draw()`:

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

Use Android's `CountDownTimer` for a simple fixed-duration round. Create and start it on the UI thread (which has a Looper), and cancel it when the Activity or view is destroyed. For example, in `CustomView`:

```java
private volatile int secondsLeft;
private CountDownTimer countDownTimer;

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
            // Stage 9: report the final score to MainActivity.
        }
    }.start();
}
```

The `volatile` field makes this simple countdown value visible when the render thread reads it; it does not make other shared game state thread-safe. Keep timer callbacks and render-thread state coordinated. `CountDownTimer` is not a replacement for the game loop, and do not subtract one second per 50 Hz tick.

**Checkpoint:** Run a short round and verify the timer decreases once per second while the bin continues moving smoothly between timer ticks.

## Stage 9: Send the final score to the UI thread with `Handler`

The render thread must not create or show an `AlertDialog`. Android UI belongs on the main (UI) thread. A `Handler` created with the main `Looper` provides a message path from the game/view back to the Activity.

In `MainActivity`, create the handler on the main Looper and show the dialog when it receives the final score:

```java
private Handler gameEndHandler;

@Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_main);
    gameEndHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message message) {
            int finalScore = message.arg1;
            showFinishedDialog(finalScore);
        }
    };
}
```

Pass the handler to `CustomView` by adding it to the constructor (for example, `new CustomView(this, width, height, gameEndHandler)`) and storing it in a field. When the timer expires, send a message rather than showing UI directly:

```java
Message message = finishHandler.obtainMessage();
message.arg1 = game.getScore();
finishHandler.sendMessage(message);
```

The Activity's handler runs on the UI thread, so it can safely create and show the result dialog. If you add message types later, use `message.what` to distinguish them. Also cancel the countdown and stop/join the render thread when the Activity or surface is destroyed; do not leave background work holding an Activity or drawing to a dead surface.

**Final checkpoint:** Trace the score from `Game`, through the message, to the dialog. Run a complete round, verify the dialog appears on the UI thread, and use its restart action to begin a clean new round.

## Before you finish

- The Activity measures the host view and passes its dimensions into the game.
- `Game` owns logical objects and game rules; sprites draw the state they are given.
- Each successful surface lock is matched by one post/unlock, even if drawing fails.
- The render thread respects surface and Activity lifecycle, and shared game state has a clear thread-ownership strategy.
- The nominal 50 Hz simulation tick, animation rate, and one-second countdown are kept distinct.
- Game completion reaches the UI thread before any dialog is shown.