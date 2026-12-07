package ets2painelweb.keys;

public interface KeySender {

    void pressAndRelease(int scancode, int holdMs, int pauseAfterReleaseMs);

    String foregroundProcessNameLowercaseWithoutExe();
}
