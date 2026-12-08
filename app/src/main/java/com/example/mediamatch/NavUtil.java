package com.example.mediamatch;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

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
        int inactiveColor = ContextCompat.getColor(activity, R.color.textMuted);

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
                    int innerWidth = pillContainer.getWidth() - pillContainer.getPaddingLeft() - pillContainer.getPaddingRight();
                    itemWidth = (int) (innerWidth / 4f);
                }
                if (itemWidth <= 0) return true;

                int targetWidth = Math.max(1, itemWidth - (int) (4 * density));
                float targetX = targetView.getLeft() + ((itemWidth - targetWidth) / 2f);

                ViewGroup.LayoutParams lp = indicator.getLayoutParams();
                lp.width = targetWidth;
                indicator.setLayoutParams(lp);
                indicator.animate().cancel();

                for (int i = 0; i < navs.length; i++) {
                    if (i != activeIndex && (sourceIndex == -1 || i != sourceIndex)) {
                        setInactiveStyle(navs[i], inactiveColor);
                    }
                }

                if (sourceIndex >= 0 && sourceIndex != activeIndex && sourceIndex < navs.length) {
                    TextView sourceView = navs[sourceIndex];
                    int srcWidth = sourceView.getWidth() > 0 ? sourceView.getWidth() : itemWidth;
                    float startX = sourceView.getLeft() + ((srcWidth - targetWidth) / 2f);

                    indicator.setTranslationX(startX);
                    indicator.setVisibility(View.VISIBLE);
                    indicator.setAlpha(1.0f);
                    indicator.setScaleX(1.0f);
                    indicator.setScaleY(1.0f);

                    setActiveStyle(sourceView, density);
                    setInactiveStyle(targetView, inactiveColor);

                    ArgbEvaluator evaluator = new ArgbEvaluator();
                    ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
                    anim.setDuration(210);
                    anim.setInterpolator(new PathInterpolator(0.22f, 1f, 0.36f, 1f));
                    anim.addUpdateListener(animation -> {
                        float fraction = animation.getAnimatedFraction();
                        indicator.setTranslationX(startX + ((targetX - startX) * fraction));
                        interpolateTab(sourceView, 1.0f - fraction, inactiveColor, evaluator, density);
                        interpolateTab(targetView, fraction, inactiveColor, evaluator, density);
                    });
                    anim.addListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(Animator animation) {
                            indicator.setTranslationX(targetX);
                            setActiveStyle(targetView, density);
                            setInactiveStyle(sourceView, inactiveColor);
                        }
                    });
                    anim.start();
                } else {
                    indicator.setTranslationX(targetX);
                    indicator.setVisibility(View.VISIBLE);
                    indicator.setAlpha(1.0f);
                    indicator.setScaleX(1.0f);
                    indicator.setScaleY(1.0f);
                    setActiveStyle(targetView, density);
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
        tv.setAlpha(0.84f + (0.16f * p));
        float scale = 1.0f + (0.02f * p);
        tv.setScaleX(scale);
        tv.setScaleY(scale);
        tv.setTranslationY(0f);
    }

    private static void setActiveStyle(TextView tv, float density) {
        if (tv == null) return;
        tv.setTextColor(ACTIVE_COLOR);
        tv.setAlpha(1.0f);
        tv.setCompoundDrawableTintList(ColorStateList.valueOf(ACTIVE_COLOR));
        tv.setScaleX(1.02f);
        tv.setScaleY(1.02f);
        tv.setTranslationY(0f);
    }

    private static void setInactiveStyle(TextView tv, int inactiveColor) {
        if (tv == null) return;
        tv.setTextColor(inactiveColor);
        tv.setAlpha(0.84f);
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
                tab.animate().scaleX(0.95f).scaleY(0.95f).setDuration(70)
                        .withEndAction(() -> tab.animate().scaleX(1.02f).scaleY(1.02f).setDuration(100).start())
                        .start();
            }
            return;
        }
        View tab = activity.findViewById(getNavId(target));
        if (tab != null) {
            tab.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        }

        boolean isEditorMode = isEditor(activity);
        Class<?> targetClass;
        if (target == 0) targetClass = isEditorMode ? EditorHomeActivity.class : HomeClientActivity.class;
        else if (target == 1) targetClass = isEditorMode ? EditorOrdersActivity.class : OrderClientActivity.class;
        else if (target == 2) targetClass = ChatListActivity.class;
        else targetClass = ProfileActivity.class;

        Intent intent = new Intent(activity, targetClass);
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
        intent.putExtra("nav_source_index", current);
        activity.startActivity(intent);
        activity.finish();
        activity.overridePendingTransition(0, 0);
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
