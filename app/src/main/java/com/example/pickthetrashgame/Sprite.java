package com.example.pickthetrashgame;

import android.graphics.Bitmap;
import android.graphics.Canvas;

public class Sprite {
    protected float x;
    protected float y;
    protected float width;
    protected float height;
    protected Bitmap bitmap;

    public Sprite(float x, float y, float width, float height, Bitmap bitmap) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.bitmap = bitmap;
    }

    public void update() {
        // TODO Stage 5: add per-tick behavior where appropriate.
    }

    public void draw(Canvas canvas) {
        // TODO Stage 2: draw the bitmap (or a placeholder rectangle).
    }

    public boolean contains(float touchX, float touchY) {
        // TODO Stage 6: test whether a point is inside this sprite.
        return false;
    }

    public boolean intersects(Sprite other) {
        // TODO Stage 6: test whether this sprite overlaps another sprite.
        return false;
    }
}