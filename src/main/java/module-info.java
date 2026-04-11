/**
 * The core module of Project Sparkle, where base API and implementation resides.
 * <p>This module is always required to use the Sparkle framework. You can optionally connect other Sparkle modules
 * for additional functionality.
 */
module ru.fokinatorr.sparkle.core {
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
    requires ru.fokinatorr.lwjgl.util.exceptions;
    requires java.compiler;
    requires java.management;
    requires org.joml;
    requires com.google.j2objc.annotations;
    requires org.checkerframework.checker.qual;

    exports ru.fokinatorr.sparkle.assets;
    exports ru.fokinatorr.sparkle.audio;
    exports ru.fokinatorr.sparkle.audio.io;
    exports ru.fokinatorr.sparkle.context;
    exports ru.fokinatorr.sparkle.effect;
    exports ru.fokinatorr.sparkle.effect.graphics;
    exports ru.fokinatorr.sparkle.effect.sounds;
    exports ru.fokinatorr.sparkle.event;
    exports ru.fokinatorr.sparkle.event.annotation;
    exports ru.fokinatorr.sparkle.event.dispatcher;
    exports ru.fokinatorr.sparkle.event.input;
    exports ru.fokinatorr.sparkle.event.lifecycle;
    exports ru.fokinatorr.sparkle.graphics;
    exports ru.fokinatorr.sparkle.graphics.font;
    exports ru.fokinatorr.sparkle.graphics.image;
    exports ru.fokinatorr.sparkle.graphics.io;
    exports ru.fokinatorr.sparkle.graphics.render;
    exports ru.fokinatorr.sparkle.graphics.render.framebuffer;
    exports ru.fokinatorr.sparkle.graphics.render.surface;
    exports ru.fokinatorr.sparkle.graphics.render.renderer;
    exports ru.fokinatorr.sparkle.graphics.vector;
    exports ru.fokinatorr.sparkle.phys2d;
    exports ru.fokinatorr.sparkle.stage;
    exports ru.fokinatorr.sparkle.stage.sprite;
    exports ru.fokinatorr.sparkle.util;
    exports ru.fokinatorr.sparkle.util.stopwatch;
    exports ru.fokinatorr.sparkle.util.concurrent;
    exports ru.fokinatorr.sparkle.util.concurrent.atomic;
    exports ru.fokinatorr.sparkle.variable;
}