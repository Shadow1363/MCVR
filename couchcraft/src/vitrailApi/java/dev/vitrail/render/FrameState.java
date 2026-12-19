package dev.vitrail.render;
import dev.vitrail.pack.target.PackDirectives;

// Compile-only signatures for optional Vitrail 0.13 integration. Never packaged.
public class FrameState {
    public native PackDirectives directives();
    public native void directives(PackDirectives value);
    public native boolean endFlashShadows();
    public native void endFlashShadows(boolean value);
    public native void oldHandLight(boolean value);
}
