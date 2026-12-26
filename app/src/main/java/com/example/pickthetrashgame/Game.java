package com.example.pickthetrashgame;

import android.content.Context;
import android.graphics.Canvas;

public class Game {
    private final Context context;
    private final float playAreaWidth;
    private final float playAreaHeight;
    private Bin bin;
    private Sprite trash;
    private int score;

    public Game(Context context, float width, float height) {
        this.context = context;
        playAreaWidth = width;
        playAreaHeight = height;
        // TODO Stage 3: load assets, create sprites, and initialize game state.
    }

    public void update() {
        // TODO Stage 5: update logical objects once per game tick.
    }

    public void draw(Canvas canvas) {
        // TODO Stage 3: draw every logical object; do not change game state here.
    }

    public int getScore() {
        return score;
    }
}