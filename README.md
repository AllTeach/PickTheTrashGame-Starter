# Pick the Trash — Student Starter

This is a deliberately incomplete Android Studio project for building a small game engine in stages. It includes the Android/Gradle setup, the play-area layout, and the game's image assets. The Java classes are scaffolding: students implement the engine and game behavior.

**Start with [TUTORIAL.md](TUTORIAL.md)** for the concepts, implementation steps, code examples, and checkpoints. This README is the quick project overview.

Open the cloned repository folder as its own project in Android Studio. Run the blank app first, then complete the tutorial stages in order. Keep the UI thread responsible for Android UI and use the `Game` class for game state and rules.

## Starter files

- `MainActivity.java` — Activity and host layout; add the measured game view in Stage 1.
- `CustomView.java` — `SurfaceView` and `Runnable` scaffold for rendering and input.
- `Game.java` — game-state and rules scaffold.
- `Sprite.java` — logical drawable object scaffold.
- `Bin.java` — specialized moving sprite scaffold.
- `app/src/main/res/drawable/bin.png` and `cigarette.png` — supplied game art.

The app should build and launch before you implement the TODOs; it will show an empty play area. Each stage adds a small, testable piece of behavior.