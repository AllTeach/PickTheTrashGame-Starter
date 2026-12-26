package com.example.pickthetrashgame;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.widget.FrameLayout;

public class MainActivity extends AppCompatActivity {
    private FrameLayout frmView;
    private CustomView gameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        frmView = findViewById(R.id.frmView);

        // TODO Stage 1: after frmView is measured, create CustomView with its width
        // and height, then add the game view to this FrameLayout.
    }
}