package com.example.mediamatch;

import android.widget.TextView;

public class ChatUnreadUtil {
    public static void listenUnreadBadge(TextView navChat, boolean active) {
        // NavUtil owns the bottom navigation tab tint and active state.
        // Keeping this method as a no-op avoids attaching redundant Firestore listeners per screen.
    }
}
