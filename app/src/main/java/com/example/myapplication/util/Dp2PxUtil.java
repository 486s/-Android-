package com.example.myapplication.util;

import android.content.Context;
import android.util.DisplayMetrics;

public class Dp2PxUtil {
    /**
     * dp转px工具方法：解决不同分辨率手机的适配问题
     * @param context 上下文
     * @param dp 待转换的dp值
     * @return 转换后的px值
     */
    public static int dp2px(Context context, int dp) {
        DisplayMetrics displayMetrics = context.getResources().getDisplayMetrics();
        return (int) (dp * displayMetrics.density + 0.5f); // +0.5f保证四舍五入
    }
}
