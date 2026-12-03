package com.group_finity.mascot.image;

import java.awt.Component;

public interface TranslucentWindow {
   Component asComponent();

   void setImage(NativeImage var1);

   void updateImage();

   void dispose();

   void setAlwaysOnTop(boolean var1);

   /** Whole-window opacity 0-255 for fades; platforms without support ignore it. */
   default void setOpacityLevel(int alpha) { }
}
