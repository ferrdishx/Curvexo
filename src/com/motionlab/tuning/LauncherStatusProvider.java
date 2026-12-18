package com.motionlab.tuning;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;

public final class LauncherStatusProvider extends ContentProvider {
    private static volatile IBinder launcher;
    private static volatile String lastGesture;

    public static String lastGesture() { return lastGesture; }
    private static final IBinder.DeathRecipient PROCESS_DIED = new IBinder.DeathRecipient() {
        @Override public void binderDied() { }

        @Override public void binderDied(IBinder dead) {
            synchronized (LauncherStatusProvider.class) {
                if (launcher == dead) launcher = null;
            }
        }
    };

    @Override public boolean onCreate() { return true; }

    public static boolean isConnected() {
        IBinder current = launcher;
        return current != null && current.isBinderAlive();
    }

    public static synchronized void clear() {
        if (launcher != null) launcher.unlinkToDeath(PROCESS_DIED, 0);
        launcher = null;
        lastGesture = null;
    }

    private static synchronized void confirm(IBinder process) {
        if (process == null || process == launcher) return;
        try {
            process.linkToDeath(PROCESS_DIED, 0);
        } catch (RemoteException dead) {
            return;
        }
        clear();
        launcher = process;
    }

    @Override public Bundle call(String method, String arg, Bundle extras) {
        if (!"confirm".equals(method) || extras == null) return null;
        String[] packages = getContext().getPackageManager().getPackagesForUid(Binder.getCallingUid());
        if (packages == null) return null;
        for (String name : packages) {
            if ("com.android.launcher3".equals(name) || "org.lineageos.trebuchet".equals(name)) {
                IBinder process = extras.getBinder("process");
                synchronized (LauncherStatusProvider.class) {
                    confirm(process);
                    if (process != null && process == launcher &&
                            ("opening".equals(arg) || "return".equals(arg))) lastGesture = arg;
                }
                break;
            }
        }
        return null;
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection,
            String[] selectionArgs, String sortOrder) { return null; }
    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection,
            String[] selectionArgs) { return 0; }
}
