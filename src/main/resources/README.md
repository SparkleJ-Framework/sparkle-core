Project Sparkle (SFNS)
==========

<abbr title="Sparkle Framework is Not Scratch">SFNS</abbr> *(code name Sparkle; later Sparkle)*
is a Java-based framework for creating graphical applications with an API inspired by MIT Scratch. 
It provides a modern, object-oriented approach to building interactive applications and 
many customization options, while maintaining the simplicity and accessibility that Scratch is known for.

## Project Goals

These goals are what this project aims at achieving, in chronological order. Below each goal is a brief description of why
it matters, and when it was created (approximately).
1. *Provide a Scratch-like API with Java code instead of code blocks, but offer more flexibility without making things harder overall.*
   - Some, like me, find code blocks and many restrictions very inconvenient for project creation. Sparkle fixes those issues
   by removing these two altogether. APIs are more flexible, and Java code is used instead of code blocks.
   - This goal was the primary fuel for working on Sparkle ever since the very beginning (June 2025).
2. *Create a bridge between Scratch and Java worlds, allowing to advance step-by-step and allowing Scratchers to learn Java
and get a taste of real-world programming.*
   - Schools nowadays (in profile IT classes!) often teach students only procedural programming paradigm (which first appeared in good old **C**) 
   and basics of programming, focusing mostly on working with existing software, which is usually *not even remotely* related to programming. 
   - As a result, students that want to learn programming don't get any idea about real-world programming. Especially the OOP paradigm,
   the one that skyrocketed in popularity and is very practical today.
   - Sparkle solves that by providing a well-structured OOP-based interface and layers of simplification for newbies. Maybe it's even
   school-friendly? We'll find out some day...
   - This goal was placed in March 2026, and was already fulfilled upon its placement :]
3. *Prove that Java is not "old and slow", but rather a good choice for graphical apps.*
   - Many people think Java is a very slow platform for an unexplainable reason... Maybe because it was like that in its early days.
   Nowadays, it's completely different. JIT compilers can optimize JVM bytecode at runtime so good, it can compete against GCC-compiled
   C/C++ binaries, and sometimes even exceed their performance!
   - Moreover, performance isn't everything. Take a look at *Minecraft*, a very popular and beloved game. Original Minecraft is written
   in Java (with LWJGL for C++ bindings, and Sparkle uses LWJGL!). You might say it's not optimal, but that's because of the game's code itself,
   not the platform. Many optimization mods exist (like OptiFine, Sodium, etc.) and with them, the game runs *much* faster.
   - Sparkle has a potential to prove the world Java is evolving like any other platform, including C++ and Python. Maybe it will even
   revive Java gaming? Or it's just me `(._.);`
   - This goal was placed in April 2026.

## Overview

While Sparkle shares conceptual similarities with Scratch, it's a completely different framework, with some aspects of its own design. 
The framework allows developers to write Java code instead of using code blocks, providing greater flexibility and access to Java's extensive ecosystem.

### This project is for you if:
- You want more power and flexibility than what can be achieved through block scripts;
- You know about Scratch and want something closer to its syntax;
- You know basic OOP and Java and want to advance your Java skills without being constrained or limited.

### This project is *not* for you if:
- You prefer code blocks instead of writing code, or if Java structures scare you;
- You prefer simplicity to flexibility;
- You want an exact copy of Scratch's model in Java.

*Don't take it too personally if any of these statements are true for you! You still can try out Sparkle; this paragraph acts
as a warning that you **might** not enjoy coding with it, **not** as a restriction layer. `(^u^)`*

---

## Core Features

- **Sprite-based programming**: Create and manipulate sprites with properties like position, rotation, costumes, and sounds
- **Stage management**: Control the application stage with backdrops, custom drawing, and layer management
- **Event-driven architecture**: Comprehensive event system for handling user input, stage state changes, and custom events
- **Graphics rendering**: 2D rendering capabilities with support for transformations, effects, and custom drawing
- **Audio support**: Play and manipulate sounds with various effects
- **Physics**: 2D hitbox system for collision detection

## Key Components

TODO: This is a draft, reformat when done
1. sprites, stages, event dispatcher - basic Scratch-like components
2. variables, lists (via `.variable` subpackage), custom "blocks" (in Java these are just methods!) - advanced Scratch-like features
3. application context, vanilla components (audio manager, graphics manager, etc.), custom user-made components - advanced-level features

## Getting Started

TODO: make a template project when done and tell about "Sparkle" IDE plugin here

Enjoy! :D

---

## Development Status

The framework is currently under active development with most core features implemented.

_Note: The project is **still in beta**_; feel free to contribute via pull requests, apply for the beta testing programme,
suggest features and improvements, and report bugs/issues. Make sure to be constructive in your posts, _nobody_ likes
whiners/spammers ;)

## License

MIT License - see [the license](LICENSE) file for details.