package com.example.pickthetrashgame;

import android.content.Context;
import android.graphics.Canvas;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

public class CustomView extends SurfaceView implements Runnable {
    private final SurfaceHolder holder;
    private final float playAreaWidth;
    private final float playAreaHeight;
    private Game game;
    private Thread renderThread;
    private volatile boolean running;

    public CustomView(Context context, float width, float height) {
        super(context);
        playAreaWidth = width;
        playAreaHeight = height;
        holder = getHolder();

        // TODO Stage 3: construct Game with the context and measured dimensions.
    }

    @Override
    public void run() {
        // TODO Stage 5: update the game and render at an approximately 50 Hz tick.
    }

    private void drawSurface() {
        // TODO Stage 4: validate, lock, draw, and safely post the canvas.
    }

    public void newGame() {
        // TODO Stage 5: reset game state; the surface callbacks own the render thread.
    }
}