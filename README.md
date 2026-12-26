# Pick the Trash — Student Starter

This is a deliberately incomplete Android Studio project for building a small game engine in stages. It includes the Android/Gradle setup, the play-area layout, and the game's image assets. The Java classes are scaffolding: students implement the engine and game behavior.

Open this folder (`student-starter`) as its own project in Android Studio. Run the blank app first, then complete the stages below in order. Keep the UI thread responsible for Android UI and use the `Game` class for game state and rules.

## Stages

1. **Pass play-area dimensions.** In `MainActivity`, wait until `frmView` has been measured. Create `CustomView` with that view's width and height, then add it to the frame. Use those same coordinates for drawing and touch.
2. **Create drawable objects.** Implement `Sprite` using the supplied `Bitmap` assets, position, and size. Draw without changing the sprite's state. Make `Bin` a specialized sprite.
3. **Build game state.** In `Game`, load and scale `bin` and `cigarette` images, create the objects within the measured bounds, and own the score and game rules.
4. **Draw through a surface.** In `CustomView`, use `SurfaceHolder` and a background render thread. Check that the surface is valid, lock a canvas, clear and draw the game, then always release it with `unlockCanvasAndPost` in a `finally` block. Never keep the canvas after posting. Add surface lifecycle handling so the render thread starts and stops safely.
5. **Add the engine tick.** Implement the game update and an approximately 50-tick-per-second loop. Remember that sleeping 20 ms after update and drawing is only an approximation, not a guaranteed 50 Hz rate. Keep the one-second game countdown separate from the simulation tick.
6. **Add touch and collision.** Drag the trash sprite, detect overlap with the bin, update the score, and reposition the objects. Decide how UI-thread touch input is safely handed to game state owned by the render thread.
7. **Add bitmap-frame animation.** Create an animated sprite with a frame array. Advance its frame from update logic, wrap at the end, and throttle it (for example, one frame every five 50 Hz ticks, about 10 fps). Drawing must not advance the animation.
8. **Report game completion.** As the final stage, send the score from the game/view to `MainActivity` with a `Handler` bound to the main Looper. Show the result dialog on the UI thread, never on the render thread.

## Starter files

- `MainActivity.java` — Activity and host layout; add the measured game view in Stage 1.
- `CustomView.java` — `SurfaceView` and `Runnable` scaffold for rendering and input.
- `Game.java` — game-state and rules scaffold.
- `Sprite.java` — logical drawable object scaffold.
- `Bin.java` — specialized moving sprite scaffold.
- `app/src/main/res/drawable/bin.png` and `cigarette.png` — supplied game art.

## Important correctness notes

- A `Canvas` is a drawing API; `SurfaceView` owns a separately managed surface, and `SurfaceHolder` lets the render thread lock and post drawing work to it.
- `SurfaceHolder` locking protects access to the surface, not the game's objects. Design synchronization or single-thread ownership for state touched by both input and rendering.
- Always release a successfully locked canvas, including when drawing fails. Do not draw with it after `unlockCanvasAndPost`.
- Handle surface destruction and Activity/view lifecycle so a worker thread cannot outlive its drawing surface.
- A 20 ms sleep is a pacing estimate; update/draw time and OS scheduling affect the actual rate.