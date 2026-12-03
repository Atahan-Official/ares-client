package com.ares.client.nativeruntime

import android.view.Surface

object AresNativeBridge {
    init {
        System.loadLibrary("ares_native")
    }

    @JvmStatic
    external fun nativeSetEnv(key: String, value: String)

    @JvmStatic
    external fun nativeAttachSurface(surface: Surface)

    @JvmStatic
    external fun nativeDetachSurface()

    @JvmStatic
    external fun nativeLaunchJvm(jliLibraryPath: String, jvmArgs: Array<String>): Int
}
