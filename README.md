# Platformer2D

A [libGDX](https://libgdx.com/) project generated with [gdx-liftoff](https://github.com/libgdx/gdx-liftoff).

This project was generated with a template including simple application launchers and a main class extending `Game` that sets the first screen.

## 🎮 Game Features

- Procedurally generated maps using BSP (Binary Space Partitioning)
- Animated player character with 4-direction movement
- Collectible items (health and score)
- Moving enemies
- Shooting mechanics
- Tile-based level design with sprites and animations

## 📚 Documentation

- **[Sprites and Tiles Guide](SPRITES_AND_TILES_GUIDE.md)** - Comprehensive guide on how to use sprites and tiles in libGDX (Spanish)
- **[Assets Documentation](assets/README.md)** - Information about the sprite sheets and tilesets used in the game

## 🎨 Assets

The game uses sprite sheets and tilesets for all visual elements:
- `player.png` - 128x128 player sprite sheet with 4-direction animations
- `tileset.png` - 128x64 tileset with walls, floors, doors, ladders, and platforms
- Various item sprites (health, score, bullets, enemies)

See [assets/README.md](assets/README.md) for detailed asset specifications.

## Platforms

- `core`: Main module with the application logic shared by all platforms.
- `lwjgl3`: Primary desktop platform using LWJGL3; was called 'desktop' in older docs.
- `android`: Android mobile platform. Needs Android SDK.

## Gradle

This project uses [Gradle](https://gradle.org/) to manage dependencies.
The Gradle wrapper was included, so you can run Gradle tasks using `gradlew.bat` or `./gradlew` commands.
Useful Gradle tasks and flags:

- `--continue`: when using this flag, errors will not stop the tasks from running.
- `--daemon`: thanks to this flag, Gradle daemon will be used to run chosen tasks.
- `--offline`: when using this flag, cached dependency archives will be used.
- `--refresh-dependencies`: this flag forces validation of all dependencies. Useful for snapshot versions.
- `android:lint`: performs Android project validation.
- `build`: builds sources and archives of every project.
- `cleanEclipse`: removes Eclipse project data.
- `cleanIdea`: removes IntelliJ project data.
- `clean`: removes `build` folders, which store compiled classes and built archives.
- `eclipse`: generates Eclipse project data.
- `idea`: generates IntelliJ project data.
- `lwjgl3:jar`: builds application's runnable jar, which can be found at `lwjgl3/build/libs`.
- `lwjgl3:run`: starts the application.
- `test`: runs unit tests (if any).

Note that most tasks that are not specific to a single project can be run with `name:` prefix, where the `name` should be replaced with the ID of a specific project.
For example, `core:clean` removes `build` folder only from the `core` project.
