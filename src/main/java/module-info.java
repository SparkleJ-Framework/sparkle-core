/**
 * The core module of Project Sparkle, where base API and implementation resides.
 * <p>This module is always required to use the Sparkle framework. You can optionally connect other Sparkle modules
 * for additional functionality.
 */
module net.fokinatorr.sparkle.core {
    requires it.unimi.dsi.fastutil;
    requires static lombok;
    requires org.slf4j;
    requires java.desktop;
    requires org.lwjgl;
    requires org.lwjgl.glfw;
    requires org.lwjgl.openal;
    requires org.lwjgl.opengl;
    requires org.lwjgl.nanovg;
    requires org.lwjgl.stb;
    requires net.fokinatorr.lwjglexceptions.al;
    requires java.compiler;
    requires java.management;
    requires org.joml;
    requires poly2tri;

    exports net.fokinatorr.sparkle;
    exports net.fokinatorr.sparkle.assets;
    exports net.fokinatorr.sparkle.audio;
    exports net.fokinatorr.sparkle.audio.io;
    exports net.fokinatorr.sparkle.context;
    exports net.fokinatorr.sparkle.effect;
    exports net.fokinatorr.sparkle.effect.graphics;
    exports net.fokinatorr.sparkle.effect.sounds;
    exports net.fokinatorr.sparkle.event;
    exports net.fokinatorr.sparkle.event.annotation;
    exports net.fokinatorr.sparkle.event.dispatcher;
    exports net.fokinatorr.sparkle.event.input;
    exports net.fokinatorr.sparkle.event.lifecycle;
    exports net.fokinatorr.sparkle.graphics;
//    exports net.fokinatorr.sparkle.graphics.impl.gl to net.fokinatorr.sparkle.ext3d;
//    exports net.fokinatorr.sparkle.graphics.impl.gl.element to net.fokinatorr.sparkle.ext3d;
//    exports net.fokinatorr.sparkle.graphics.impl.gl.shader to net.fokinatorr.sparkle.ext3d;
    exports net.fokinatorr.sparkle.graphics.font;
    exports net.fokinatorr.sparkle.graphics.image;
    exports net.fokinatorr.sparkle.graphics.io;
    exports net.fokinatorr.sparkle.graphics.render;
    exports net.fokinatorr.sparkle.graphics.render.framebuffer;
    exports net.fokinatorr.sparkle.graphics.render.surface;
    exports net.fokinatorr.sparkle.graphics.render.renderer;
    exports net.fokinatorr.sparkle.phys;
    exports net.fokinatorr.sparkle.phys2d;
    exports net.fokinatorr.sparkle.stage;
    exports net.fokinatorr.sparkle.stage.sprite;
    exports net.fokinatorr.sparkle.util;
    exports net.fokinatorr.sparkle.util.stopwatch;
    exports net.fokinatorr.sparkle.util.concurrent;
    exports net.fokinatorr.sparkle.util.concurrent.atomic;
    exports net.fokinatorr.sparkle.variable;

    uses net.fokinatorr.sparkle.NativeExtractor;
}