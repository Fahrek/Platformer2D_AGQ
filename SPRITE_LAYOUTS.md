# Sprite Sheet and Tileset Layouts

This document provides visual descriptions of how the sprite sheets and tilesets are organized.

## Player Sprite Sheet (player.png)

**Dimensions:** 128x128 pixels  
**Tile Size:** 32x32 pixels  
**Layout:** 4×4 grid

```
┌─────────┬─────────┬─────────┬─────────┐
│ Down 0  │ Down 1  │ Down 2  │ Down 3  │  Row 0: Walking Down
├─────────┼─────────┼─────────┼─────────┤
│ Left 0  │ Left 1  │ Left 2  │ Left 3  │  Row 1: Walking Left
├─────────┼─────────┼─────────┼─────────┤
│ Right 0 │ Right 1 │ Right 2 │ Right 3 │  Row 2: Walking Right
├─────────┼─────────┼─────────┼─────────┤
│ Up 0    │ Up 1    │ Up 2    │ Up 3    │  Row 3: Walking Up
└─────────┴─────────┴─────────┴─────────┘
```

**Usage in Code:**
```java
TextureRegion[][] frames = TextureRegion.split(playerTexture, 32, 32);

// Extract walking down frames (row 0)
TextureRegion[] walkDownFrames = new TextureRegion[4];
for (int i = 0; i < 4; i++) {
    walkDownFrames[i] = frames[0][i];
}

// Create animation (0.1 seconds per frame = 10 FPS)
Animation<TextureRegion> walkDown = new Animation<>(0.1f, walkDownFrames);
```

**Animation Details:**
- Each direction has 4 frames for smooth animation
- Frame rate: 0.1 seconds per frame (10 FPS)
- Animation mode: Loop (repeats continuously)
- Character features:
  - Head: Ellipse with lighter shade
  - Body: Rectangle in main color
  - Arms: Small rectangles (animated)
  - Legs: Rectangles with animated offset

## Tileset (tileset.png)

**Dimensions:** 128x64 pixels  
**Tile Size:** 32x32 pixels  
**Layout:** 4×2 grid

```
┌──────────┬──────────┬──────────┬──────────┐
│   Wall   │  Floor   │   Door   │  Ladder  │  Row 0: Environment
│ (brick)  │ (dark)   │ (green)  │ (yellow) │
├──────────┼──────────┼──────────┼──────────┤
│ Platform │ Reserved │ Reserved │ Reserved │  Row 1: Platforms & Future
│  (wood)  │          │          │          │
└──────────┴──────────┴──────────┴──────────┘
```

**Tile Descriptions:**

### Row 0, Column 0: Wall
- **Color:** Gray (128, 128, 128)
- **Pattern:** Brick texture with horizontal and vertical lines
- **Border:** Dark gray (80, 80, 80)
- **Property:** `solid = true`
- **Use:** Impassable boundaries, room walls

### Row 0, Column 1: Floor
- **Color:** Dark gray (60, 60, 60)
- **Pattern:** Vertical grooves every 8 pixels
- **Border:** Very dark gray (40, 40, 40)
- **Property:** `solid = false`
- **Use:** Walkable ground inside rooms

### Row 0, Column 2: Door
- **Color:** Green (0, 200, 0)
- **Pattern:** Panel outline with doorknob
- **Border:** Dark green (0, 150, 0)
- **Property:** `solid = false`
- **Use:** Connections between rooms

### Row 0, Column 3: Ladder
- **Color:** Yellow/Brown (180, 140, 60)
- **Pattern:** Vertical rails with horizontal rungs
- **Background:** Transparent
- **Property:** `solid = false`
- **Use:** Vertical connections between floors

### Row 1, Column 0: Platform
- **Color:** Brown (139, 90, 43)
- **Pattern:** Horizontal wood grain lines
- **Border:** Dark brown (100, 60, 20)
- **Property:** `solid = true`
- **Use:** Floating platforms, obstacles

### Row 1, Columns 1-3: Reserved
- Available for future tile types
- Suggestions: lava, water, ice, spikes, etc.

**Usage in Code:**
```java
Texture tileset = new Texture(Gdx.files.internal("tileset.png"));
TextureRegion[][] tiles = TextureRegion.split(tileset, 32, 32);

// Get specific tiles
TextureRegion wallTile = tiles[0][0];
TextureRegion floorTile = tiles[0][1];
TextureRegion platformTile = tiles[1][0];

// Create TiledMapTile
StaticTiledMapTile mapTile = new StaticTiledMapTile(wallTile);
mapTile.getProperties().put("solid", true);
```

## Individual Sprites

### Health Item (health_item.png)
**Dimensions:** 20×20 pixels  
**Design:** Red heart shape
```
     ♥♥♥ ♥♥♥
   ♥♥♥♥♥♥♥♥♥
  ♥♥♥♥♥♥♥♥♥♥
  ♥♥♥♥♥♥♥♥♥♥
   ♥♥♥♥♥♥♥♥
     ♥♥♥♥♥
      ♥♥♥
```
- **Base Color:** Red (255, 50, 50)
- **Outline:** Dark red (200, 0, 0)
- **Effect:** Restores 20 health points
- **Quantity:** 15 spawned per map

### Score Item (score_item.png)
**Dimensions:** 20×20 pixels  
**Design:** Golden coin with $ symbol
```
    ╔═════╗
   ║  $  ║
   ║     ║
    ╚═════╝
```
- **Base Color:** Gold (255, 215, 0)
- **Border:** Dark gold (218, 165, 32)
- **Shine:** Light yellow (255, 250, 205)
- **Effect:** Adds 10 score points
- **Quantity:** 15 spawned per map

### Bullet (bullet.png)
**Dimensions:** 8×8 pixels  
**Design:** Small circular projectile
```
  ████
 ██████
 ██████
  ████
```
- **Base Color:** Red (255, 100, 100)
- **Outline:** Dark red (200, 50, 50)
- **Speed:** 400 pixels/second
- **Limit:** Maximum 2 bullets active at once
- **Cooldown:** 0.3 seconds between shots

### Target/Enemy (target.png)
**Dimensions:** 24×24 pixels  
**Design:** Purple blob with eyes
```
    ████████
  ████████████
 ██████████████
██  ●●  ●●  ██
 ██████████████
  ████████████
```
- **Body Color:** Purple (180, 50, 200)
- **Outline:** Dark purple (140, 30, 160)
- **Eyes:** White with black pupils
- **Speed:** 50 pixels/second
- **Behavior:** Moves between two points
- **Damage:** -10 health on collision
- **Points:** +50 score when destroyed

## Asset Creation Notes

All sprites were created programmatically using Python + PIL for consistency and ease of modification. The key characteristics:

1. **Consistent Sizing:** All grid-based assets use 32×32 tiles
2. **Clear Outlines:** All sprites have visible borders for clarity
3. **Color Coding:** Different colors for different object types
4. **Transparency:** PNG format with alpha channel where needed
5. **Simple Designs:** Easy to replace with professional artwork

## Extending the Assets

### Adding New Animations to Player
To add jumping or attacking animations:
1. Expand player.png to 128×160 (5 rows)
2. Add new row with 4 frames
3. Update code to load new animation:
```java
TextureRegion[] jumpFrames = new TextureRegion[4];
for (int i = 0; i < 4; i++) {
    jumpFrames[i] = frames[4][i]; // Row 4
}
Animation<TextureRegion> jump = new Animation<>(0.1f, jumpFrames);
```

### Adding New Tile Types
To add more tiles (water, lava, etc.):
1. Expand tileset.png height by 32 pixels
2. Add new row with tiles
3. Load in code:
```java
TextureRegion waterTile = tiles[2][0]; // New row 2
```

### Creating Custom Assets
Replace the programmatically generated sprites with custom artwork:
1. Maintain the same dimensions
2. Use PNG format with transparency
3. Follow the same grid layout
4. No code changes needed - just replace the files!

## Performance Considerations

### Memory Usage
```
player.png:        1.4 KB (128×128 RGBA)
tileset.png:       591 bytes (128×64 RGBA)
health_item.png:   206 bytes (20×20 RGBA)
score_item.png:    372 bytes (20×20 RGBA)
bullet.png:        128 bytes (8×8 RGBA)
target.png:        242 bytes (24×24 RGBA)
─────────────────────────────────────────
Total:            ~3 KB for all game sprites
```

### GPU Considerations
- All textures use power-of-2 adjacent dimensions (optimal for GPU)
- Small total size allows entire asset set to fit in GPU memory
- Using TextureRegion instead of separate textures reduces draw calls

### Loading Strategy
```java
// Load once at game start
public void show() {
    playerTexture = new Texture("player.png");
    tileset = new Texture("tileset.png");
    // ... etc
}

// Dispose when done
public void dispose() {
    playerTexture.dispose();
    tileset.dispose();
    // ... etc
}
```

## Tools Used

### Asset Creation
- **Python 3.12** with **Pillow 12.0.0**
- Script: `/tmp/create_assets.py`
- Total generation time: ~1 second

### Asset Editing (Recommended)
- **Aseprite** - For pixel-perfect sprite editing
- **GIMP** - For general image manipulation
- **Tiled** - For creating tilemap layouts
- **TexturePacker** - For creating optimized atlases

## Summary

The sprite sheets and tilesets follow standard libGDX conventions:
- ✅ Grid-based layout for easy splitting
- ✅ Power-of-2 adjacent dimensions
- ✅ PNG format with transparency
- ✅ Clear organization and documentation
- ✅ Small file sizes
- ✅ Easy to extend or replace

All assets are designed to be placeholder-friendly while maintaining professional structure for future enhancement.
