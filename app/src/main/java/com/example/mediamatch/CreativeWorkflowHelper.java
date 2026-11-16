package com.example.mediamatch;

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
            workflow.sectionTitle = "WORKFLOW UI/UX DESIGN & PROTOTYPING";
            workflow.stepTitles = new String[]{"Brief & Riset", "Wireframing", "UI & Prototype", "Design Handoff"};
            workflow.stepCodes = new String[]{"01", "02", "03", "04"};
            workflow.stageNames = new String[]{"STAGE 1: BRIEF & RISET", "STAGE 2: WIREFRAMING", "STAGE 3: UI & PROTOTYPE", "STAGE 4: DESIGN HANDOFF"};
            workflow.tags = new String[]{"FIGMA", "PROTOTYPE", "WIREFRAME"};
            workflow.tagBgDrawables = new int[]{R.drawable.bg_track_tag_uiux, R.drawable.bg_track_tag_uiux, R.drawable.bg_track_tag_uiux};
            workflow.tagColors = new int[]{Color.parseColor("#0284C7"), Color.parseColor("#0284C7"), Color.parseColor("#0284C7")};
            workflow.resultHeaderTitle = "HASIL PROTOTYPE & HANDOFF ASSET";
            workflow.resultButtonLabel = "Preview / Unduh Prototype UI/UX";
        } else if (combined.contains("poster") || combined.contains("desain grafis") || combined.contains("graphic") ||
                combined.contains("grafis") || combined.contains("banner") || combined.contains("flyer") ||
                combined.contains("pamflet") || combined.contains("logo") || combined.contains("ilustrasi") ||
                combined.contains("illustrator") || combined.contains("photoshop") || combined.contains("vector") ||
                combined.contains("vektor") || combined.contains("branding") || combined.contains("desain")) {
            workflow.type = CreativeType.POSTER_DESIGN;
            workflow.categoryBadge = "DESAIN & POSTER";
            workflow.badgeBgRes = R.drawable.bg_track_tag_poster;
            workflow.badgeTextColor = Color.parseColor("#8B5CF6");
            workflow.sectionTitle = "WORKFLOW DESAIN GRAFIS & POSTER";
            workflow.stepTitles = new String[]{"Brief & Moodboard", "Sketsa Konsep", "Desain Digital", "Hi-Res Export"};
            workflow.stepCodes = new String[]{"01", "02", "03", "04"};
            workflow.stageNames = new String[]{"STAGE 1: BRIEF & MOODBOARD", "STAGE 2: SKETSA KONSEP", "STAGE 3: DESAIN DIGITAL", "STAGE 4: HI-RES EXPORT"};
            workflow.tags = new String[]{"VECTOR", "SOURCE FILE", "300 DPI"};
            workflow.tagBgDrawables = new int[]{R.drawable.bg_track_tag_poster, R.drawable.bg_track_tag_photo, R.drawable.bg_track_tag_video};
            workflow.tagColors = new int[]{Color.parseColor("#8B5CF6"), Color.parseColor("#14B8A6"), Color.parseColor("#9F1239")};
            workflow.resultHeaderTitle = "HASIL MASTER DESAIN & SOURCE FILE";
            workflow.resultButtonLabel = "Preview / Unduh Desain Hi-Res";
        } else if (combined.contains("motion") || combined.contains("animasi") || combined.contains("animation") ||
                combined.contains("2d") || combined.contains("3d") || combined.contains("blender") ||
                combined.contains("after effects") || combined.contains("cinema 4d") || combined.contains("rigging")) {
            workflow.type = CreativeType.MOTION_ANIMATION;
            workflow.categoryBadge = "MOTION & ANIMASI";
            workflow.badgeBgRes = R.drawable.bg_track_tag_motion;
            workflow.badgeTextColor = Color.parseColor("#EC4899");
            workflow.sectionTitle = "WORKFLOW MOTION & ANIMASI";
            workflow.stepTitles = new String[]{"Storyboard", "Asset Design", "Animasi Gerak", "Final Render"};
            workflow.stepCodes = new String[]{"01", "02", "03", "04"};
            workflow.stageNames = new String[]{"STAGE 1: STORYBOARD", "STAGE 2: ASSET DESIGN", "STAGE 3: ANIMASI GERAK", "STAGE 4: FINAL RENDER"};
            workflow.tags = new String[]{"STORYBOARD", "KEYFRAMES", "RENDER 60FPS"};
            workflow.tagBgDrawables = new int[]{R.drawable.bg_track_tag_motion, R.drawable.bg_track_tag_motion, R.drawable.bg_track_tag_motion};
            workflow.tagColors = new int[]{Color.parseColor("#EC4899"), Color.parseColor("#EC4899"), Color.parseColor("#EC4899")};
            workflow.resultHeaderTitle = "HASIL MASTER ANIMASI & RENDER";
            workflow.resultButtonLabel = "Preview / Unduh Video Animasi";
        } else if (combined.contains("foto") || combined.contains("photo") || combined.contains("retouch") ||
                combined.contains("lightroom") || combined.contains("pas foto") || combined.contains("wedding")) {
            workflow.type = CreativeType.PHOTO_EDITING;
            workflow.categoryBadge = "PHOTO EDITING";
            workflow.badgeBgRes = R.drawable.bg_track_tag_photo;
            workflow.badgeTextColor = Color.parseColor("#14B8A6");
            workflow.sectionTitle = "WORKFLOW PHOTO RETOUCHING";
            workflow.stepTitles = new String[]{"Raw Ingest", "Color Grading", "Retouch Detail", "Export Hi-Res"};
            workflow.stepCodes = new String[]{"01", "02", "03", "04"};
            workflow.stageNames = new String[]{"STAGE 1: RAW INGEST", "STAGE 2: COLOR GRADING", "STAGE 3: RETOUCH DETAIL", "STAGE 4: EXPORT HI-RES"};
            workflow.tags = new String[]{"RAW FORMAT", "COLOR GRADE", "HIGH-RES"};
            workflow.tagBgDrawables = new int[]{R.drawable.bg_track_tag_photo, R.drawable.bg_track_tag_photo, R.drawable.bg_track_tag_photo};
            workflow.tagColors = new int[]{Color.parseColor("#14B8A6"), Color.parseColor("#14B8A6"), Color.parseColor("#14B8A6")};
            workflow.resultHeaderTitle = "HASIL FOTO RETOUCH & WARNA";
            workflow.resultButtonLabel = "Preview / Unduh Foto Hasil";
        } else if (combined.contains("video") || combined.contains("reels") || combined.contains("tiktok") ||
                combined.contains("youtube") || combined.contains("premiere") || combined.contains("davinci") ||
                combined.contains("capcut") || combined.contains("vlog") || combined.contains("sinematik") ||
                combined.contains("cinematic")) {
            workflow.type = CreativeType.VIDEO_EDITING;
            workflow.categoryBadge = "VIDEO EDITING";
            workflow.badgeBgRes = R.drawable.bg_track_tag_video;
            workflow.badgeTextColor = Color.parseColor("#9F1239");
            workflow.sectionTitle = "WORKFLOW POST-PRODUCTION VIDEO";
            workflow.stepTitles = new String[]{"Brief & Ingest", "Rough Cut", "Color / SFX", "Master Render"};
            workflow.stepCodes = new String[]{"01", "02", "03", "04"};
            workflow.stageNames = new String[]{"STAGE 1: BRIEF & INGEST", "STAGE 2: ROUGH CUT", "STAGE 3: COLOR / SFX", "STAGE 4: MASTER RENDER"};
            workflow.tags = new String[]{"V1 CUT", "A1 AUDIO", "COLOR GRADE"};
            workflow.tagBgDrawables = new int[]{R.drawable.bg_track_tag_video, R.drawable.bg_track_tag_photo, R.drawable.bg_track_tag_uiux};
            workflow.tagColors = new int[]{Color.parseColor("#9F1239"), Color.parseColor("#14B8A6"), Color.parseColor("#0284C7")};
            workflow.resultHeaderTitle = "HASIL MASTER VIDEO & REVIEW";
            workflow.resultButtonLabel = "Preview / Unduh Hasil Video";
        } else {
            workflow.type = CreativeType.GENERAL;
            workflow.categoryBadge = "KARYA KREATIF";
            workflow.badgeBgRes = R.drawable.bg_track_tag_video;
            workflow.badgeTextColor = Color.parseColor("#9F1239");
            workflow.sectionTitle = "WORKFLOW PRODUKSI KREATIF";
            workflow.stepTitles = new String[]{"Brief & Bahan", "Draft Karya", "Review Revisi", "Final Delivery"};
            workflow.stepCodes = new String[]{"01", "02", "03", "04"};
            workflow.stageNames = new String[]{"STAGE 1: BRIEF & BAHAN", "STAGE 2: DRAFT KARYA", "STAGE 3: REVIEW REVISI", "STAGE 4: FINAL DELIVERY"};
            workflow.tags = new String[]{"KARYA ASLI", "REVISI RESMI", "COMMERCIAL"};
            workflow.tagBgDrawables = new int[]{R.drawable.bg_track_tag_video, R.drawable.bg_track_tag_photo, R.drawable.bg_track_tag_uiux};
            workflow.tagColors = new int[]{Color.parseColor("#9F1239"), Color.parseColor("#14B8A6"), Color.parseColor("#0284C7")};
            workflow.resultHeaderTitle = "HASIL MASTER KARYA & REVIEW";
            workflow.resultButtonLabel = "Preview / Unduh Hasil Proyek";
        }

        return workflow;
    }
}

