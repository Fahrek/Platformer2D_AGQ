# Game Assets

This directory contains the sprite sheets and textures used in the game.

## Sprites

### player.png
- Size: 128x128 pixels
- Format: 4x4 grid of 32x32 pixel frames
- Layout:
  - Row 0: Walking Down animation (4 frames)
  - Row 1: Walking Left animation (4 frames)
  - Row 2: Walking Right animation (4 frames)
  - Row 3: Walking Up animation (4 frames)

### tileset.png
- Size: 128x64 pixels
- Format: 4x2 grid of 32x32 pixel tiles
- Layout (Row 0):
  - Tile 0: Wall (gray brick pattern)
  - Tile 1: Floor (dark gray)
  - Tile 2: Door (green with panel)
  - Tile 3: Ladder (yellow/brown)
- Layout (Row 1):
  - Tile 0: Platform (brown wood)
  - Tiles 1-3: (reserved for future use)

### health_item.png
- Size: 20x20 pixels
- Description: Red heart icon for health pickups

### score_item.png
- Size: 20x20 pixels
- Description: Yellow coin icon for score pickups

### bullet.png
- Size: 8x8 pixels
- Description: Small red projectile

### target.png
- Size: 24x24 pixels
- Description: Purple enemy blob with eyes

## Usage

These assets are loaded using libGDX's `Texture` and `TextureRegion` classes:

```java
// Load sprite sheet
Texture playerTexture = new Texture(Gdx.files.internal("player.png"));
TextureRegion[][] frames = TextureRegion.split(playerTexture, 32, 32);

// Load tileset
Texture tilesetTexture = new Texture(Gdx.files.internal("tileset.png"));
TextureRegion[][] tiles = TextureRegion.split(tilesetTexture, 32, 32);

// Load simple textures
Texture bulletTexture = new Texture(Gdx.files.internal("bullet.png"));
```

## Replacing with Custom Assets

To replace these with your own artwork:
1. Maintain the same dimensions and layout for sprite sheets
2. Use PNG format with transparency (RGBA)
3. For player animations, ensure 4 frames per direction for smooth animation
4. For tiles, maintain 32x32 pixel size for consistency
