# Guía: Cómo sustituir figuras geométricas por tiles y sprites con animaciones 2D en libGDX

## Resumen de los cambios realizados

Este proyecto originalmente usaba figuras geométricas generadas programáticamente (usando `Pixmap`) para todos los elementos visuales del juego. Ahora utiliza **sprite sheets** y **tilesets** reales, que es la práctica recomendada en libGDX.

## ¿Qué son Tiles y Sprites?

### Tiles (Baldosas)
Los **tiles** son imágenes pequeñas y reutilizables que se utilizan para construir mapas. En lugar de dibujar cada píxel del mapa, se cargan tiles predefinidos y se colocan en una cuadrícula.

**Ventajas:**
- Memoria eficiente (una imagen se reutiliza muchas veces)
- Fácil de editar (cambias un tile y se actualiza en todo el mapa)
- Ideal para elementos del entorno (paredes, suelos, plataformas)

### Sprites
Los **sprites** son imágenes que representan objetos o personajes del juego. Pueden ser estáticos o animados.

**Ventajas:**
- Mayor calidad visual
- Animaciones fluidas con frames
- Fácil de reemplazar con arte profesional

## Estructura de archivos creada

```
assets/
├── player.png          # Sprite sheet del jugador (128x128, grid 4x4)
├── tileset.png         # Conjunto de tiles (128x64, grid 4x2)
├── health_item.png     # Sprite de objeto de vida (20x20)
├── score_item.png      # Sprite de objeto de puntos (20x20)
├── bullet.png          # Sprite de bala (8x8)
├── target.png          # Sprite de enemigo (24x24)
└── README.md           # Documentación de assets
```

## Cambios principales en el código

### 1. Cargar Sprite Sheets (GameScreen.java)

**Antes (con Pixmap):**
```java
private Texture createPlayerSpriteSheet() {
    Pixmap pixmap = new Pixmap(128, 128, Pixmap.Format.RGBA8888);
    // ... dibujar cuadrados de colores ...
    Texture texture = new Texture(pixmap);
    pixmap.dispose();
    return texture;
}
```

**Después (cargando archivo):**
```java
private void loadPlayerAnimations() {
    // Cargar sprite sheet del jugador desde archivo
    playerSpriteSheet = new Texture(Gdx.files.internal("player.png"));
    
    // Dividir en regiones de 32x32 píxeles
    TextureRegion[][] tmp = TextureRegion.split(playerSpriteSheet, 32, 32);
    
    // Crear arrays para cada dirección (4 frames cada una)
    TextureRegion[] walkDownFrames = new TextureRegion[4];
    TextureRegion[] walkLeftFrames = new TextureRegion[4];
    // ... etc
    
    // Crear animaciones
    walkDown = new Animation<>(0.1f, walkDownFrames);
    walkLeft = new Animation<>(0.1f, walkLeftFrames);
    // ... etc
}
```

### 2. Cargar Tilesets

**Antes (con createColorTexture):**
```java
wallTexture = createColorTexture(128, 128, 128);
floorTexture = createColorTexture(50, 50, 50);
```

**Después (cargando tileset):**
```java
// Cargar tileset completo
Texture tilesetTexture = new Texture(Gdx.files.internal("tileset.png"));
TextureRegion[][] tileRegions = TextureRegion.split(tilesetTexture, 32, 32);

// Extraer tiles individuales
TextureRegion wallRegion = tileRegions[0][0];   // Fila 0, Columna 0
TextureRegion floorRegion = tileRegions[0][1];  // Fila 0, Columna 1
TextureRegion doorRegion = tileRegions[0][2];   // Fila 0, Columna 2
TextureRegion ladderRegion = tileRegions[0][3]; // Fila 0, Columna 3

// Crear tiles para el TiledMap
StaticTiledMapTile wallTile = new StaticTiledMapTile(wallRegion);
wallTile.getProperties().put("solid", true);
```

### 3. Cargar Sprites Simples

**Antes:**
```java
bulletTexture = createColorTexture(255, 0, 0);
targetTexture = createColorTexture(255, 0, 255);
```

**Después:**
```java
bulletTexture = new Texture(Gdx.files.internal("bullet.png"));
targetTexture = new Texture(Gdx.files.internal("target.png"));
```

### 4. Gestión de Memoria (Dispose)

**Importante:** Siempre liberar las texturas cuando no se necesiten:

```java
@Override
public void dispose() {
    playerSpriteSheet.dispose();
    healthItemTexture.dispose();
    scoreItemTexture.dispose();
    bulletTexture.dispose();
    targetTexture.dispose();
    if (wallTexture != null) {
        wallTexture.dispose();
    }
}
```

## Conceptos clave de libGDX para Sprites y Tiles

### TextureRegion
Una **TextureRegion** es una porción rectangular de una textura. Es muy útil para sprite sheets porque permite acceder a frames individuales sin crear múltiples archivos.

```java
// Crear una región desde coordenadas
TextureRegion region = new TextureRegion(texture, x, y, width, height);

// Dividir automáticamente en grid
TextureRegion[][] regions = TextureRegion.split(texture, tileWidth, tileHeight);
```

### Animation<TextureRegion>
Maneja la secuencia de frames para crear animaciones:

```java
Animation<TextureRegion> walkAnimation = new Animation<>(
    0.1f,                    // Duración de cada frame (segundos)
    frame1, frame2, frame3   // Frames de la animación
);

// En el render loop:
stateTime += delta;
TextureRegion currentFrame = walkAnimation.getKeyFrame(stateTime, true); // true = loop
batch.draw(currentFrame, x, y);
```

### TiledMap y TiledMapTileLayer
Para mapas basados en tiles:

```java
TiledMap map = new TiledMap();
TiledMapTileLayer layer = new TiledMapTileLayer(width, height, tileWidth, tileHeight);

// Crear un tile
StaticTiledMapTile tile = new StaticTiledMapTile(textureRegion);
tile.getProperties().put("solid", true); // Propiedades personalizadas

// Colocar tile en el mapa
TiledMapTileLayer.Cell cell = new TiledMapTileLayer.Cell();
cell.setTile(tile);
layer.setCell(x, y, cell);

// Renderizar
OrthogonalTiledMapRenderer renderer = new OrthogonalTiledMapRenderer(map);
renderer.render();
```

## Herramientas recomendadas para crear assets

### Para Sprite Sheets:
- **TexturePacker** (incluido con libGDX): Combina múltiples imágenes en un atlas optimizado
- **Aseprite**: Editor de pixel art con soporte para animaciones
- **Piskel**: Editor online gratuito para pixel art

### Para Tilesets:
- **Tiled Map Editor**: El estándar de la industria para crear mapas de tiles
- **GIMP/Photoshop**: Para diseñar los tiles individuales

### Para generar assets programáticamente (como en este proyecto):
- **Python + PIL/Pillow**: Para crear sprites de prueba rápidamente
- **GIMP Script-Fu**: Automatización de creación de assets

## Ejemplo completo: Añadir un nuevo sprite animado

1. **Crear el sprite sheet** (por ejemplo, enemy.png de 64x32, con 2 frames de 32x32):
```
Frame 0: Enemigo con ojos abiertos
Frame 1: Enemigo con ojos cerrados
```

2. **Colocar en assets/**:
```
assets/enemy.png
```

3. **Cargar en el código**:
```java
// En show() o constructor
Texture enemySheet = new Texture(Gdx.files.internal("enemy.png"));
TextureRegion[][] frames = TextureRegion.split(enemySheet, 32, 32);

TextureRegion[] enemyFrames = new TextureRegion[2];
enemyFrames[0] = frames[0][0];
enemyFrames[1] = frames[0][1];

Animation<TextureRegion> enemyAnimation = new Animation<>(0.2f, enemyFrames);
```

4. **Renderizar**:
```java
// En render()
stateTime += delta;
TextureRegion frame = enemyAnimation.getKeyFrame(stateTime, true);
batch.draw(frame, enemyX, enemyY, 32, 32);
```

5. **Limpiar**:
```java
// En dispose()
enemySheet.dispose();
```

## Mejores prácticas

1. **Usa potencias de 2**: Las texturas deben tener dimensiones como 32, 64, 128, 256, 512, etc. para mejor rendimiento en GPU

2. **Agrupa sprites relacionados**: Un solo sprite sheet con todas las animaciones de un personaje es más eficiente que archivos separados

3. **Usa TextureAtlas para proyectos grandes**: libGDX incluye TexturePacker para crear atlas optimizados

4. **Siempre libera recursos**: Llama a `dispose()` en todas las texturas cuando termines de usarlas

5. **Usa Gdx.files.internal()**: Es la forma correcta de cargar assets que están en la carpeta assets/

6. **Considera el tamaño**: Sprites muy grandes pueden causar problemas de memoria en dispositivos móviles

## Recursos adicionales

- [Documentación oficial de libGDX - Graphics](https://libgdx.com/wiki/graphics/)
- [Tutorial de TextureAtlas](https://libgdx.com/wiki/graphics/2d/2d-textureatlas)
- [Guía de 2D Animation](https://libgdx.com/wiki/graphics/2d/2d-animation)
- [Tiled Map Editor](https://www.mapeditor.org/)

## Conclusión

La transición de figuras geométricas generadas programáticamente a sprites y tiles reales:
- Mejora significativamente el aspecto visual del juego
- Facilita la colaboración con artistas
- Mejora el rendimiento (especialmente con TextureAtlas)
- Hace el código más mantenible y profesional

Los cambios realizados en este proyecto demuestran el patrón estándar de libGDX para gestionar assets 2D.
