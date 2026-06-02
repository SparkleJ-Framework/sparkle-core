SparkleJ Framework Core Module
===
The core module of [Sparkle](https://github.com/SparkleJ-Framework), which has the base classes and interfaces for graphical development, such as:
* interfaces for the graphics engine (e.g. `GraphicsManager`, `RenderingContext`, `Renderer`) 
and a default OpenGL-based implementation (may change in the future);
* interfaces for the audio engine (e.g. `AudioManager`, `SoundInstance`) and a default OpenAL-based implementation;
* `EventDispatcher` for event firing/handling;

Also contains [Scratch](https://scratch.mit.edu)-like classes:
* `Variable`, `VariableStorage` for assigning variables to objects;
* `Sprite` as a basic 2D renderable object;
* `Stage` as a renderable object container and sprite manager.

To get started, see the `SparkleApp` class.

*This is the only mandatory dependency for working with Sparkle.* You can optionally connect extension modules for additional features.