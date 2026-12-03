package com.archean.demo.stream;

import android.app.Application;

import ru.noties.jlatexmath.JLatexMathAndroid;

public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        JLatexMathAndroid.init(this);
    }
}
