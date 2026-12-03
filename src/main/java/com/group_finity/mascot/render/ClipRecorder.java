package com.group_finity.mascot.render;

import com.group_finity.mascot.Mascot;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;

/**
 * Records a short looping GIF of the screen area around a companion (for visual review and
 * for sharing clips). Saved to Videos\ShinobiMate. Captures only that small region.
 */
public final class ClipRecorder {
    private static final Logger log = Logger.getLogger(ClipRecorder.class.getName());
    private static volatile boolean recording;

    private ClipRecorder() { }

    public static boolean recording() { return recording; }

    public static void record(Mascot mascot, int seconds) {
        if (recording) return;
        recording = true;
        Thread t = new Thread(() -> {
            try {
                Path out = capture(mascot, Math.max(2, Math.min(15, seconds)));
                com.group_finity.mascot.brain.Notifier.tray(com.group_finity.mascot.ui.Theme.t("تم حفظ المقطع: ", "Clip saved: ") + out.getFileName());
                try { java.awt.Desktop.getDesktop().open(out.getParent().toFile()); } catch (Exception ignored) { }
            } catch (Exception ex) {
                log.log(Level.WARNING, "Clip recording failed", ex);
                com.group_finity.mascot.brain.Notifier.tray(com.group_finity.mascot.ui.Theme.t("تعذر تسجيل المقطع", "Could not record the clip"));
            } finally {
                recording = false;
            }
        }, "ShinobiMate clip recorder");
        t.setDaemon(true);
        t.start();
    }

    private static Path capture(Mascot mascot, int seconds) throws Exception {
        Robot robot = new Robot();
        int fps = 20;
        int frames = seconds * fps;
        List<BufferedImage> images = new ArrayList<>(frames);
        Rectangle first = mascot.getBounds();
        int size = Math.max(256, Math.max(first.width, first.height) * 3);
        long start = System.nanoTime();
        for (int i = 0; i < frames; i++) {
            Rectangle b = mascot.getBounds();
            Rectangle area = new Rectangle((int) b.getCenterX() - size / 2, (int) b.getCenterY() - size / 2, size, size);
            images.add(robot.createScreenCapture(area));
            long due = start + (i + 1) * 1_000_000_000L / fps;
            long wait = (due - System.nanoTime()) / 1_000_000L;
            if (wait > 0) Thread.sleep(wait);
        }
        Path folder = Path.of(System.getProperty("user.home"), "Videos", "ShinobiMate");
        Files.createDirectories(folder);
        Path file = folder.resolve("clip-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".gif");
        writeGif(images, file, 1000 / fps);
        return file;
    }

    private static void writeGif(List<BufferedImage> frames, Path file, int delayMs) throws Exception {
        ImageWriter writer = ImageIO.getImageWritersBySuffix("gif").next();
        try (ImageOutputStream out = ImageIO.createImageOutputStream(file.toFile())) {
            writer.setOutput(out);
            writer.prepareWriteSequence(null);
            for (BufferedImage frame : frames) {
                BufferedImage rgb = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_RGB);
                rgb.createGraphics().drawImage(frame, 0, 0, null);
                ImageTypeSpecifier type = ImageTypeSpecifier.createFromRenderedImage(rgb);
                IIOMetadata meta = writer.getDefaultImageMetadata(type, writer.getDefaultWriteParam());
                String format = meta.getNativeMetadataFormatName();
                IIOMetadataNode root = (IIOMetadataNode) meta.getAsTree(format);
                IIOMetadataNode gce = child(root, "GraphicControlExtension");
                gce.setAttribute("disposalMethod", "none");
                gce.setAttribute("userInputFlag", "FALSE");
                gce.setAttribute("transparentColorFlag", "FALSE");
                gce.setAttribute("delayTime", Integer.toString(Math.max(2, delayMs / 10)));
                gce.setAttribute("transparentColorIndex", "0");
                IIOMetadataNode apps = child(root, "ApplicationExtensions");
                IIOMetadataNode loop = new IIOMetadataNode("ApplicationExtension");
                loop.setAttribute("applicationID", "NETSCAPE");
                loop.setAttribute("authenticationCode", "2.0");
                loop.setUserObject(new byte[]{1, 0, 0});
                apps.appendChild(loop);
                meta.setFromTree(format, root);
                writer.writeToSequence(new IIOImage(rgb, null, meta), writer.getDefaultWriteParam());
            }
            writer.endWriteSequence();
        } finally {
            writer.dispose();
        }
    }

    private static IIOMetadataNode child(IIOMetadataNode root, String name) {
        for (int i = 0; i < root.getLength(); i++) if (root.item(i).getNodeName().equalsIgnoreCase(name)) return (IIOMetadataNode) root.item(i);
        IIOMetadataNode node = new IIOMetadataNode(name);
        root.appendChild(node);
        return node;
    }
}
