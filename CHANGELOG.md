Changelog
===

## v0.1-beta

Initial release.

### Features

- Audio with OpenAL, graphics with OpenGL & GLFW
- Scratch-like API though classes `Stage`, `Sprite`, `EventDispatcher` and others
- `SparkleApp` as the entry point class
- Keyboard & mouse input through events
- Most Scratch-like functionality
- Natives bundled for: Linux amd64, Windows amd64, macOS arm64, macOS x86_64. You may add your own through
  implementing `NativeExtractor` interface.

### Known Issues

- Inputs can only be retrieved passively (through event handlers). Active querying in next version!
- Some graphic effects are broken
- Not very efficient use of memory
- Custom shaders are not supported
- Headful tests only done on `Ubuntu`+`Wayland` (audio & graphics may not work on `Windows` and `macOS`)
- Text rendering classes exist, but are not used yet