package com.example.mediamatch;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.TextView;

public class NavUtil {
    private static final int ACTIVE_COLOR = Color.WHITE;

    public static void saveRole(Context context, String role) {
        if (context == null || role == null) return;
        context.getSharedPreferences("user_role_pref", Context.MODE_PRIVATE)
                .edit()
                .putString("user_role", role.toLowerCase().trim())
                .apply();
    }

    public static boolean isEditor(Context context) {
        if (context == null) return false;
        String role = context.getSharedPreferences("user_role_pref", Context.MODE_PRIVATE)
                .getString("user_role", "");
        if ("editor".equalsIgnoreCase(role)) return true;
        if ("client".equalsIgnoreCase(role)) return false;

        if (context instanceof Activity) {
            String name = ((Activity) context).getClass().getSimpleName();
            return name.contains("Editor");
        }
        return false;
    }

    public static void setupClientNav(Activity activity, int activeIndex) {
        View indicator = activity.findViewById(R.id.nav_indicator);
        View navHome = activity.findViewById(R.id.nav_home);
        View navOrder = activity.findViewById(R.id.nav_order);
        View navChat = activity.findViewById(R.id.nav_chat);
        View navProfile = activity.findViewById(R.id.nav_profile);
        View pillContainer = activity.findViewById(R.id.nav_pill_container);

        if (indicator == null || navHome == null || navOrder == null || navChat == null
                || navProfile == null || pillContainer == null || activeIndex < 0 || activeIndex > 3) return;

        TextView[] navs = {
                (TextView) navHome,
                (TextView) navOrder,
                (TextView) navChat,
                (TextView) navProfile
        };
        int sourceIndex = activity.getIntent().getIntExtra("nav_source_index", -1);
        boolean isNight = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        int inactiveColor = Color.parseColor(isNight ? "#B59CA7" : "#755D66");

        if (pillContainer.getParent() instanceof View) {
            ((View) pillContainer.getParent()).bringToFront();
        }

        pillContainer.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                pillContainer.getViewTreeObserver().removeOnPreDrawListener(this);
                if (activity.isFinishing()) return true;

                float density = activity.getResources().getDisplayMetrics().density;
                TextView targetView = navs[activeIndex];
                int itemWidth = targetView.getWidth();
                if (itemWidth <= 0) {
                    itemWidth = (int) (pillContainer.getWidth() / 4f);
                }
                if (itemWidth <= 0) return true;

                int targetWidth = (int) (itemWidth * 0.85f);
                float targetX = targetView.getLeft() + (itemWidth / 2f) - (targetWidth / 2f);

                ViewGroup.LayoutParams lp = indicator.getLayoutParams();
                lp.width = targetWidth;
                indicator.setLayoutParams(lp);
                indicator.animate().cancel();
                indicator.setLayerType(View.LAYER_TYPE_HARDWARE, null);

                if (sourceIndex != -1 && sourceIndex != activeIndex && sourceIndex < navs.length) {
                    TextView sourceView = navs[sourceIndex];
                    float startX = sourceView.getLeft() + (sourceView.getWidth() / 2f) - (targetWidth / 2f);

                    indicator.setTranslationX(startX);
                    indicator.setVisibility(View.VISIBLE);
                    indicator.setAlpha(1.0f);
                    indicator.setScaleX(1.0f);
                    indicator.setScaleY(1.0f);

                    ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
                    anim.setDuration(260);
                    anim.setInterpolator(new PathInterpolator(0.22f, 1f, 0.36f, 1f));
                    ArgbEvaluator argbEvaluator = new ArgbEvaluator();
                    anim.addUpdateListener(animation -> {
                        float fraction = animation.getAnimatedFraction();
                        float currentX = startX + ((targetX - startX) * fraction);
                        indicator.setTranslationX(currentX);

                        float stretch = (float) (Math.sin(fraction * Math.PI) * 0.13);
                        indicator.setScaleX(1.0f + stretch);
                        indicator.setScaleY(1.0f - (stretch * 0.4f));

                        interpolateTab(sourceView, 1.0f - fraction, inactiveColor, argbEvaluator, density);
                        interpolateTab(targetView, fraction, inactiveColor, argbEvaluator, density);
                    });
                    anim.addListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(Animator animation) {
                            indicator.setTranslationX(targetX);
                            indicator.setScaleX(1.0f);
                            indicator.setScaleY(1.0f);
                            indicator.setLayerType(View.LAYER_TYPE_NONE, null);
                            setActiveStyle(targetView, density);
                            if (sourceView != targetView) {
                                setInactiveStyle(sourceView, inactiveColor);
                            }
                        }
                    });
                    anim.start();
                } else {
                    indicator.setTranslationX(targetX);
                    indicator.setVisibility(View.VISIBLE);
                    indicator.setAlpha(0f);
                    indicator.setScaleX(0.92f);
                    indicator.setScaleY(0.92f);
                    indicator.animate()
                            .alpha(1.0f)
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .setDuration(180)
                            .setInterpolator(new DecelerateInterpolator())
                            .withEndAction(() -> indicator.setLayerType(View.LAYER_TYPE_NONE, null))
                            .start();
                    setActiveStyle(targetView, density);
                }

                for (int i = 0; i < navs.length; i++) {
                    if (i != activeIndex && (sourceIndex == -1 || i != sourceIndex)) {
                        setInactiveStyle(navs[i], inactiveColor);
                    }
                }
                return true;
            }
        });

        navHome.setOnClickListener(v -> handleNavigation(activity, activeIndex, 0));
        navOrder.setOnClickListener(v -> handleNavigation(activity, activeIndex, 1));
        navChat.setOnClickListener(v -> handleNavigation(activity, activeIndex, 2));
        navProfile.setOnClickListener(v -> handleNavigation(activity, activeIndex, 3));
    }

    private static void interpolateTab(TextView tv, float progress, int inactiveColor, ArgbEvaluator evaluator, float density) {
        if (tv == null) return;
        float p = Math.max(0f, Math.min(1.0f, progress));
        int color = (Integer) evaluator.evaluate(p, inactiveColor, ACTIVE_COLOR);
        tv.setTextColor(color);
        tv.setCompoundDrawableTintList(ColorStateList.valueOf(color));
        float alpha = 0.72f + (0.28f * p);
        tv.setAlpha(alpha);
        float scale = 1.0f + (0.05f * p);
        tv.setScaleX(scale);
        tv.setScaleY(scale);
        tv.setTranslationY(0f);
    }

    private static void setActiveStyle(TextView tv, float density) {
        if (tv == null) return;
        tv.setTextColor(ACTIVE_COLOR);
        tv.setAlpha(1.0f);
        tv.setCompoundDrawableTintList(ColorStateList.valueOf(ACTIVE_COLOR));
        tv.setScaleX(1.05f);
        tv.setScaleY(1.05f);
        tv.setTranslationY(0f);
    }

    private static void setInactiveStyle(TextView tv, int inactiveColor) {
        if (tv == null) return;
        tv.setTextColor(inactiveColor);
        tv.setAlpha(0.72f);
        tv.setCompoundDrawableTintList(ColorStateList.valueOf(inactiveColor));
        tv.setScaleX(1.0f);
        tv.setScaleY(1.0f);
        tv.setTranslationY(0f);
    }

    private static void handleNavigation(Activity activity, int current, int target) {
        if (activity == null || activity.isFinishing()) return;
        if (current == target) {
            View tab = activity.findViewById(getNavId(target));
            if (tab != null) {
                tab.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                tab.animate().scaleX(0.92f).scaleY(0.92f).setDuration(70)
                        .withEndAction(() -> tab.animate().scaleX(1.06f).scaleY(1.06f).setDuration(100).start())
                        .start();
            }
            return;
        }
        View tab = activity.findViewById(getNavId(target));
        if (tab != null) {
            tab.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            tab.animate().scaleX(0.9f).scaleY(0.9f).setDuration(60).start();
        }

        boolean isEditorMode = isEditor(activity);
        Class<?> targetClass;
        if (target == 0) targetClass = isEditorMode ? EditorHomeActivity.class : HomeClientActivity.class;
        else if (target == 1) targetClass = isEditorMode ? EditorOrdersActivity.class : OrderClientActivity.class;
        else if (target == 2) targetClass = ChatListActivity.class;
        else targetClass = ProfileActivity.class;

        Intent intent = new Intent(activity, targetClass);
        intent.putExtra("nav_source_index", current);
        activity.startActivity(intent);
        activity.finish();
        activity.overridePendingTransition(R.anim.no_anim, R.anim.no_anim);
    }

    private static int getNavId(int index) {
        switch (index) {
            case 0: return R.id.nav_home;
            case 1: return R.id.nav_order;
            case 2: return R.id.nav_chat;
            case 3: return R.id.nav_profile;
            default: return R.id.nav_home;
        }
    }
}
