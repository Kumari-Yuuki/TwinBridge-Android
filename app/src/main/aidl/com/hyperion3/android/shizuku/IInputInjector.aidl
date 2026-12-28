package com.hyperion3.android.shizuku;

interface IInputInjector {
    boolean ping();
    int getUid();
    void injectKey(int action, int keyCode, int source);
    void injectTouch(int action, int pointerCount, in int[] pointerIds, in float[] xs, in float[] ys);
    void injectJoystick(float lx, float ly, float rx, float ry, float lt, float rt, float hatX, float hatY);
    boolean startVirtualGamepad();
    void stopVirtualGamepad();
    boolean isVirtualGamepadActive();
    String getLastError();
    void updateVirtualGamepad(int hidButtons, boolean selectPressed, float lx, float ly, float rx, float ry, float lt, float rt, int hatCode);
    int updateVirtualGamepadAndPollRumble(int hidButtons, boolean selectPressed, float lx, float ly, float rx, float ry, float lt, float rt, int hatCode, boolean pollRumble);
    int pollRumble();
    void destroy();
}
