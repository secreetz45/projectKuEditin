package com.example.mediamatch;

import android.content.Context;
import android.graphics.Color;
import java.util.Locale;

public class CreativeWorkflowHelper {

    public enum CreativeType {
        GENERAL,
        MOTION_ANIMATION,
        PHOTO_EDITING,
        POSTER_DESIGN,
        UIUX,
        VIDEO_EDITING
    }

    public static class CreativeWorkflow {
        public CreativeType type;
        public String categoryBadge;
        public int badgeBgRes;
        public int badgeTextColor;
        public String sectionTitle;
        public String[] stepTitles;
        public String[] stepCodes;
        public String[] stageNames;
        public String[] tags;
        public int[] tagBgDrawables;
        public int[] tagColors;
        public String resultHeaderTitle;
        public String resultButtonLabel;
    }

    public static CreativeWorkflow getWorkflow(String... inputs) {
        return getWorkflow(null, inputs);
    }

    public static void applyCustomWorkflow(CreativeWorkflow wf, com.google.firebase.firestore.DocumentSnapshot doc) {
        if (wf == null || doc == null) return;
        String customTitle = doc.getString("customWorkflowTitle");
        if (customTitle != null && !customTitle.trim().isEmpty()) {
            wf.sectionTitle = customTitle.trim();
        }
        Object rawSteps = doc.get("customWorkflowSteps");
        if (rawSteps instanceof java.util.List && ((java.util.List<?>) rawSteps).size() == 4) {
            java.util.List<?> list = (java.util.List<?>) rawSteps;
            String[] merged = new String[4];
            for (int i = 0; i < 4; i++) {
                String item = list.get(i) == null ? "" : list.get(i).toString().trim();
                merged[i] = item.isEmpty() ? wf.stepTitles[i] : item;
            }
            wf.stepTitles = merged;
        }
    }

    private static String s(Context ctx, int resId, String fallback) {
        return ctx != null ? ctx.getString(resId) : fallback;
    }

    public static CreativeWorkflow getWorkflow(Context ctx, String... inputs) {
        CreativeWorkflow workflow = new CreativeWorkflow();
        StringBuilder sb = new StringBuilder();
        if (inputs != null) {
            for (String s : inputs) {
                if (s != null) sb.append(s).append(" ");
            }
        }
        String combined = sb.toString().toLowerCase(Locale.ROOT);

        if (combined.contains("ui") || combined.contains("ux") || combined.contains("figma") ||
                combined.contains("web design") || combined.contains("website") || combined.contains("wireframe") ||
                combined.contains("prototype") || combined.contains("mobile design") || combined.contains("app design") ||
                combined.contains("antarmuka")) {
            workflow.type = CreativeType.UIUX;
            workflow.categoryBadge = "UI/UX DESIGN";
            workflow.badgeBgRes = R.drawable.bg_track_tag_uiux;
            workflow.badgeTextColor = Color.parseColor("#0284C7");
            workflow.sectionTitle = s(ctx, R.string.wf_uiux_sec, "WORKFLOW UI/UX DESIGN & PROTOTYPING");
            workflow.stepTitles = new String[]{
                    s(ctx, R.string.wf_uiux_s1, "Brief & Riset"),
                    s(ctx, R.string.wf_uiux_s2, "Wireframing"),
                    s(ctx, R.string.wf_uiux_s3, "UI & Prototype"),
                    s(ctx, R.string.wf_uiux_s4, "Design Handoff")
            };
            workflow.stepCodes = new String[]{"01", "02", "03", "04"};
            workflow.stageNames = workflow.stepTitles;
            workflow.tags = new String[]{"FIGMA", "PROTOTYPE", "WIREFRAME"};
            workflow.tagBgDrawables = new int[]{R.drawable.bg_track_tag_uiux, R.drawable.bg_track_tag_uiux, R.drawable.bg_track_tag_uiux};
            workflow.tagColors = new int[]{Color.parseColor("#0284C7"), Color.parseColor("#0284C7"), Color.parseColor("#0284C7")};
            workflow.resultHeaderTitle = s(ctx, R.string.wf_uiux_res_hdr, "HASIL PROTOTYPE & HANDOFF ASSET");
            workflow.resultButtonLabel = s(ctx, R.string.wf_uiux_res_btn, "Preview / Unduh Prototype UI/UX");
        } else if (combined.contains("poster") || combined.contains("desain grafis") || combined.contains("graphic") ||
                combined.contains("grafis") || combined.contains("banner") || combined.contains("flyer") ||
                combined.contains("pamflet") || combined.contains("logo") || combined.contains("ilustrasi") ||
                combined.contains("illustrator") || combined.contains("photoshop") || combined.contains("vector") ||
                combined.contains("vektor") || combined.contains("branding") || combined.contains("desain")) {
            workflow.type = CreativeType.POSTER_DESIGN;
            workflow.categoryBadge = s(ctx, R.string.wf_poster_cat, "DESAIN & POSTER");
            workflow.badgeBgRes = R.drawable.bg_track_tag_poster;
            workflow.badgeTextColor = Color.parseColor("#8B5CF6");
            workflow.sectionTitle = s(ctx, R.string.wf_poster_sec, "WORKFLOW DESAIN GRAFIS & POSTER");
            workflow.stepTitles = new String[]{
                    s(ctx, R.string.wf_poster_s1, "Brief & Moodboard"),
                    s(ctx, R.string.wf_poster_s2, "Sketsa Konsep"),
                    s(ctx, R.string.wf_poster_s3, "Desain Digital"),
                    s(ctx, R.string.wf_poster_s4, "Export Hi-Res")
            };
            workflow.stepCodes = new String[]{"01", "02", "03", "04"};
            workflow.stageNames = workflow.stepTitles;
            workflow.tags = new String[]{"VECTOR", "SOURCE FILE", "300 DPI"};
            workflow.tagBgDrawables = new int[]{R.drawable.bg_track_tag_poster, R.drawable.bg_track_tag_photo, R.drawable.bg_track_tag_video};
            workflow.tagColors = new int[]{Color.parseColor("#8B5CF6"), Color.parseColor("#14B8A6"), Color.parseColor("#9F1239")};
            workflow.resultHeaderTitle = s(ctx, R.string.wf_poster_res_hdr, "HASIL MASTER DESAIN & SOURCE FILE");
            workflow.resultButtonLabel = s(ctx, R.string.wf_poster_res_btn, "Preview / Unduh Desain Hi-Res");
        } else if (combined.contains("motion") || combined.contains("animasi") || combined.contains("animation") ||
                combined.contains("2d") || combined.contains("3d") || combined.contains("blender") ||
                combined.contains("after effects") || combined.contains("cinema 4d") || combined.contains("rigging")) {
            workflow.type = CreativeType.MOTION_ANIMATION;
            workflow.categoryBadge = s(ctx, R.string.wf_motion_cat, "MOTION & ANIMASI");
            workflow.badgeBgRes = R.drawable.bg_track_tag_motion;
            workflow.badgeTextColor = Color.parseColor("#EC4899");
            workflow.sectionTitle = s(ctx, R.string.wf_motion_sec, "WORKFLOW MOTION & ANIMASI");
            workflow.stepTitles = new String[]{
                    s(ctx, R.string.wf_motion_s1, "Storyboard"),
                    s(ctx, R.string.wf_motion_s2, "Desain Aset"),
                    s(ctx, R.string.wf_motion_s3, "Animasi Gerak"),
                    s(ctx, R.string.wf_motion_s4, "Final Render")
            };
            workflow.stepCodes = new String[]{"01", "02", "03", "04"};
            workflow.stageNames = workflow.stepTitles;
            workflow.tags = new String[]{"STORYBOARD", "KEYFRAMES", "RENDER 60FPS"};
            workflow.tagBgDrawables = new int[]{R.drawable.bg_track_tag_motion, R.drawable.bg_track_tag_motion, R.drawable.bg_track_tag_motion};
            workflow.tagColors = new int[]{Color.parseColor("#EC4899"), Color.parseColor("#EC4899"), Color.parseColor("#EC4899")};
            workflow.resultHeaderTitle = s(ctx, R.string.wf_motion_res_hdr, "HASIL MASTER ANIMASI & RENDER");
            workflow.resultButtonLabel = s(ctx, R.string.wf_motion_res_btn, "Preview / Unduh Video Animasi");
        } else if (combined.contains("foto") || combined.contains("photo") || combined.contains("retouch") ||
                combined.contains("lightroom") || combined.contains("pas foto") || combined.contains("wedding")) {
            workflow.type = CreativeType.PHOTO_EDITING;
            workflow.categoryBadge = "PHOTO EDITING";
            workflow.badgeBgRes = R.drawable.bg_track_tag_photo;
            workflow.badgeTextColor = Color.parseColor("#14B8A6");
            workflow.sectionTitle = s(ctx, R.string.wf_photo_sec, "WORKFLOW PHOTO RETOUCHING");
            workflow.stepTitles = new String[]{
                    s(ctx, R.string.wf_photo_s1, "Raw Ingest"),
                    s(ctx, R.string.wf_photo_s2, "Color Grading"),
                    s(ctx, R.string.wf_photo_s3, "Retouch Detail"),
                    s(ctx, R.string.wf_photo_s4, "Export Hi-Res")
            };
            workflow.stepCodes = new String[]{"01", "02", "03", "04"};
            workflow.stageNames = workflow.stepTitles;
            workflow.tags = new String[]{"RAW FORMAT", "COLOR GRADE", "HIGH-RES"};
            workflow.tagBgDrawables = new int[]{R.drawable.bg_track_tag_photo, R.drawable.bg_track_tag_photo, R.drawable.bg_track_tag_photo};
            workflow.tagColors = new int[]{Color.parseColor("#14B8A6"), Color.parseColor("#14B8A6"), Color.parseColor("#14B8A6")};
            workflow.resultHeaderTitle = s(ctx, R.string.wf_photo_res_hdr, "HASIL FOTO RETOUCH & WARNA");
            workflow.resultButtonLabel = s(ctx, R.string.wf_photo_res_btn, "Preview / Unduh Foto Hasil");
        } else if (combined.contains("video") || combined.contains("reels") || combined.contains("tiktok") ||
                combined.contains("youtube") || combined.contains("premiere") || combined.contains("davinci") ||
                combined.contains("capcut") || combined.contains("vlog") || combined.contains("sinematik") ||
                combined.contains("cinematic")) {
            workflow.type = CreativeType.VIDEO_EDITING;
            workflow.categoryBadge = "VIDEO EDITING";
            workflow.badgeBgRes = R.drawable.bg_track_tag_video;
            workflow.badgeTextColor = Color.parseColor("#9F1239");
            workflow.sectionTitle = s(ctx, R.string.wf_video_sec, "WORKFLOW POST-PRODUCTION VIDEO");
            workflow.stepTitles = new String[]{
                    s(ctx, R.string.wf_video_s1, "Brief & Ingest"),
                    s(ctx, R.string.wf_video_s2, "Rough Cut"),
                    s(ctx, R.string.wf_video_s3, "Color / SFX"),
                    s(ctx, R.string.wf_video_s4, "Master Render")
            };
            workflow.stepCodes = new String[]{"01", "02", "03", "04"};
            workflow.stageNames = workflow.stepTitles;
            workflow.tags = new String[]{"V1 CUT", "A1 AUDIO", "COLOR GRADE"};
            workflow.tagBgDrawables = new int[]{R.drawable.bg_track_tag_video, R.drawable.bg_track_tag_photo, R.drawable.bg_track_tag_uiux};
            workflow.tagColors = new int[]{Color.parseColor("#9F1239"), Color.parseColor("#14B8A6"), Color.parseColor("#0284C7")};
            workflow.resultHeaderTitle = s(ctx, R.string.wf_video_res_hdr, "HASIL MASTER VIDEO & REVIEW");
            workflow.resultButtonLabel = s(ctx, R.string.wf_video_res_btn, "Preview / Unduh Hasil Video");
        } else {
            workflow.type = CreativeType.GENERAL;
            workflow.categoryBadge = s(ctx, R.string.wf_gen_cat, "KARYA KREATIF");
            workflow.badgeBgRes = R.drawable.bg_track_tag_video;
            workflow.badgeTextColor = Color.parseColor("#9F1239");
            workflow.sectionTitle = s(ctx, R.string.wf_gen_sec, "WORKFLOW PRODUKSI KREATIF");
            workflow.stepTitles = new String[]{
                    s(ctx, R.string.wf_gen_s1, "Brief & Bahan"),
                    s(ctx, R.string.wf_gen_s2, "Draft Karya"),
                    s(ctx, R.string.wf_gen_s3, "Review Revisi"),
                    s(ctx, R.string.wf_gen_s4, "Final Delivery")
            };
            workflow.stepCodes = new String[]{"01", "02", "03", "04"};
            workflow.stageNames = workflow.stepTitles;
            workflow.tags = new String[]{"CREATIVE", "REVISION", "FINAL"};
            workflow.tagBgDrawables = new int[]{R.drawable.bg_track_tag_video, R.drawable.bg_track_tag_photo, R.drawable.bg_track_tag_uiux};
            workflow.tagColors = new int[]{Color.parseColor("#9F1239"), Color.parseColor("#14B8A6"), Color.parseColor("#0284C7")};
            workflow.resultHeaderTitle = s(ctx, R.string.wf_gen_res_hdr, "HASIL MASTER KARYA & REVIEW");
            workflow.resultButtonLabel = s(ctx, R.string.wf_gen_res_btn, "Preview / Unduh Hasil Proyek");
        }

        return workflow;
    }
}

