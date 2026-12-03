package com.group_finity.mascot.image;

public interface NativeImage {
   /** Decoded ARGB pixels backing this native image, or null when the platform cannot expose them. */
   default java.awt.image.BufferedImage pixels() { return null; }
}
