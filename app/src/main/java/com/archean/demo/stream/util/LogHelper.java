package com.archean.demo.stream.util;

import android.util.Log;

public final class LogHelper {
    private LogHelper() {
    }

    public static void e(String tag, String content) {
        Log.e(tag == null ? "LogHelper" : tag, content == null ? "" : content);
    }
}
