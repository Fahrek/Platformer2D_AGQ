package cat.xibalba.agq;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;

public class GameScreen implements Screen {
    private final GameMain game;
    private final Vector2 tmpMovement = new Vector2();
    private Array<Vector2> cachedValidPositions;
    private float tileWidth;
    private float tileHeight;

    // Constantes de física (en píxeles)
    private static final float JUMP_HEIGHT = 96f; // 3 tiles
    private static final float JUMP_DISTANCE = 128f; // 4 tiles
    private static final float PLATFORM_MIN_WIDTH = 64f; // 2 tiles
    private static final float PLATFORM_MAX_WIDTH = 160f; // 5 tiles

    // Cámara y mapa
    private OrthographicCamera camera;
    private TiledMap map;
    private OrthogonalTiledMapRenderer mapRenderer;
    private TiledMapTileLayer collisionLayer;

    // Personaje
    private Vector2 playerPosition;
    private Rectangle playerBounds;
    private static final float PLAYER_SIZE = 32f;  // Tamaño visual
    private static final float COLLISION_SIZE = 28f;  // Tamaño de colisión (más pequeño)


    // Animaciones del personaje
    private Animation<TextureRegion> walkRight, walkLeft, walkUp, walkDown;
    private Animation<TextureRegion> currentAnimation;
    private float stateTime;
    private Texture playerSpriteSheet;

    // Vida y puntos
    private float health = 100f;
    private int score = 0;

    // Objetos coleccionables
    private Array<CollectableItem> items;
    private Texture healthItemTexture;
    private Texture scoreItemTexture;

    // Disparos
    private BulletPool bulletPool;
    private Array<Bullet> activeBullets;
    private static final int MAX_BULLETS = 2;
    private float shootCooldown = 0f;
    private static final float SHOOT_DELAY = 0.3f;
    private Texture bulletTexture;

    // Objetivos en movimiento
    private Array<MovingTarget> targets;
    private Texture targetTexture;

    // Dirección actual
    private Direction currentDirection = Direction.DOWN;

    private Texture wallTexture;
    private Texture floorTexture;
    private Texture doorTexture;
    private Texture ladderTexture;

    private enum Direction {
        UP, DOWN, LEFT, RIGHT
    }

    public GameScreen(GameMain game) {
        this.game = game;
    }

    @Override
    public void show() {
        // Inicializar cámara
        camera = new OrthographicCamera();
        camera.setToOrtho(false, 800, 600);

        // Inicializar posición del jugador
        playerPosition = new Vector2(400, 300);
        playerBounds = new Rectangle(playerPosition.x, playerPosition.y, PLAYER_SIZE, PLAYER_SIZE);

        // Cargar mapa (si no existe, crear uno programáticamente)
        createMap();

        // Cargar texturas y animaciones
        loadPlayerAnimations();

        // Inicializar objetos
        items = new Array<>();
        healthItemTexture = createColorTexture(0, 255, 0); // Verde para vida
        scoreItemTexture = createColorTexture(255, 215, 0); // Amarillo para puntos
        spawnItems();

        // Inicializar disparos
        bulletTexture = createColorTexture(255, 0, 0); // Rojo para balas
        bulletPool = new BulletPool();
        activeBullets = new Array<>();

        // Inicializar objetivos
        targets = new Array<>();
        targetTexture = createColorTexture(255, 0, 255); // Magenta para enemigos
        spawnTargets();

        stateTime = 0f;
    }

    private void createMap() {
        int maxAttempts = 10;
        boolean validMap = false;

        for (int attempt = 0; attempt < maxAttempts && !validMap; attempt++) {
            // Generar mapa procedural
            BSPMapGenerator generator = new BSPMapGenerator();
            Array<BSPMapGenerator.Room> generatedRooms = generator.generate();

            map = new TiledMap();
            TiledMapTileLayer layer = new TiledMapTileLayer(50, 50, 32, 32);

            // Crear texturas
            if (wallTexture == null || floorTexture == null || doorTexture == null || ladderTexture == null) {
                wallTexture = createColorTexture(128, 128, 128);
                floorTexture = createColorTexture(50, 50, 50);
                doorTexture = createColorTexture(0, 255, 0);
                ladderTexture = createColorTexture(255, 255, 0);
            }

            com.badlogic.gdx.graphics.g2d.TextureRegion wallRegion =
                new com.badlogic.gdx.graphics.g2d.TextureRegion(wallTexture);
            com.badlogic.gdx.graphics.g2d.TextureRegion floorRegion =
                new com.badlogic.gdx.graphics.g2d.TextureRegion(floorTexture);
            com.badlogic.gdx.graphics.g2d.TextureRegion doorRegion =
                new com.badlogic.gdx.graphics.g2d.TextureRegion(doorTexture);
            com.badlogic.gdx.graphics.g2d.TextureRegion ladderRegion =
                new com.badlogic.gdx.graphics.g2d.TextureRegion(ladderTexture);

            // Crear tiles con propiedades
            com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile wallTile =
                new com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile(wallRegion);
            wallTile.getProperties().put("solid", true);

            com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile floorTile =
                new com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile(floorRegion);
            floorTile.getProperties().put("solid", false);

            com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile doorTile =
                new com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile(doorRegion);
            doorTile.getProperties().put("solid", false);

            com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile ladderTile =
                new com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile(ladderRegion);
            ladderTile.getProperties().put("solid", false);

            // Inicializar todo con paredes
            for (int x = 0; x < 50; x++) {
                for (int y = 0; y < 50; y++) {
                    TiledMapTileLayer.Cell cell = new TiledMapTileLayer.Cell();
                    cell.setTile(wallTile);
                    layer.setCell(x, y, cell);
                }
            }

            // Dibujar habitaciones
            for (BSPMapGenerator.Room room : generatedRooms) {
                int x1 = (int) room.bounds.x;
                int y1 = (int) room.bounds.y;
                int x2 = (int) (room.bounds.x + room.bounds.width);
                int y2 = (int) (room.bounds.y + room.bounds.height);

                for (int x = x1; x < x2; x++) {
                    for (int y = y1; y < y2; y++) {
                        TiledMapTileLayer.Cell cell = new TiledMapTileLayer.Cell();
                        cell.setTile(floorTile);
                        layer.setCell(x, y, cell);
                    }
                }

                // Dibujar conexiones
                for (BSPMapGenerator.Connection conn : room.connections) {
                    int cx1 = (int) conn.bounds.x;
                    int cy1 = (int) conn.bounds.y;
                    int cx2 = (int) (conn.bounds.x + conn.bounds.width);
                    int cy2 = (int) (conn.bounds.y + conn.bounds.height);

                    for (int x = cx1; x < cx2; x++) {
                        for (int y = cy1; y < cy2; y++) {
                            TiledMapTileLayer.Cell cell = new TiledMapTileLayer.Cell();

                            switch (conn.type) {
                                case DOOR:
                                case DROP:
                                case PLATFORMS:
                                    cell.setTile(floorTile);
                                    break;
                                case LADDER:
                                    cell.setTile(ladderTile);
                                    break;
                            }

                            layer.setCell(x, y, cell);
                        }
                    }
                }
            }

            map.getLayers().add(layer);
            collisionLayer = layer;
            mapRenderer = new OrthogonalTiledMapRenderer(map);

            generatePlatformsForRooms(generatedRooms);

            cacheValidPositions();
            // Validar conectividad
            validMap = validateMapConnectivity();

            if (!validMap) {
                Gdx.app.log("MapGen", "Intento " + (attempt + 1) + " falló, regenerando...");
                // Limpiar recursos si es necesario
                if (map != null) {
                    map.dispose();
                }
            }
        }

        if (!validMap) {
            Gdx.app.log("MapGen", "No se pudo generar mapa válido después de " + maxAttempts + " intentos");
        }
    }

    private void generatePlatformsForRooms(Array<BSPMapGenerator.Room> rooms) {
        Texture platformTexture = createColorTexture(139, 69, 19); // Marrón
        com.badlogic.gdx.graphics.g2d.TextureRegion platformRegion =
            new com.badlogic.gdx.graphics.g2d.TextureRegion(platformTexture);
        com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile platformTile =
            new com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile(platformRegion);
        platformTile.getProperties().put("solid", true);

        for (BSPMapGenerator.Room room : rooms) {
            generatePlatformsInRoom(room, platformTile);
        }
    }

    private void generatePlatformsInRoom(BSPMapGenerator.Room room,
                                         com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile platformTile) {
        float tileSize = 32f;

        Array<Vector2> connectionPoints = new Array<>();
        for (BSPMapGenerator.Connection conn : room.connections) {
            float connCenterX = conn.bounds.x + conn.bounds.width / 2;
            float connCenterY = conn.bounds.y + conn.bounds.height / 2;
            connectionPoints.add(new Vector2(connCenterX, connCenterY));
        }

        float floorY = room.bounds.y + 1;
        float roomCenterX = room.bounds.x + room.bounds.width / 2;

        for (Vector2 target : connectionPoints) {
            float verticalDistance = Math.abs(target.y - floorY);
            int numPlatforms = (int) Math.ceil(verticalDistance / (JUMP_HEIGHT / tileSize));

            if (numPlatforms <= 1) continue;

            float currentY = floorY;
            float currentX = roomCenterX;
            int previousPlatformY = -1;
            int previousPlatformCenterX = -1;

            for (int i = 1; i < numPlatforms; i++) {
                currentY += (JUMP_HEIGHT / tileSize);
                float xOffset = (float) (Math.random() * 4 - 2);
                currentX = Math.max(room.bounds.x + 2,
                    Math.min(room.bounds.x + room.bounds.width - 4,
                        currentX + xOffset));

                float platformWidth = PLATFORM_MIN_WIDTH / tileSize +
                    (float) (Math.random() *
                        (PLATFORM_MAX_WIDTH - PLATFORM_MIN_WIDTH) / tileSize);

                int startX = (int) (currentX - platformWidth / 2);
                int endX = (int) (currentX + platformWidth / 2);
                int platformY = (int) currentY;
                int platformCenterX = (int) currentX;

                // Generar escalera entre plataformas
//                if (previousPlatformY != -1) {
//                    generateLadderBetweenPlatforms(previousPlatformCenterX, previousPlatformY,
//                        platformCenterX, platformY);
//                }

                for (int x = startX; x <= endX; x++) {
                    if (x >= room.bounds.x && x < room.bounds.x + room.bounds.width) {
                        // No bloquear conexiones
                        if (isBlockingConnection(x, platformY, room.connections)) {
                            continue;
                        }

                        // No colocar cerca de puertas/corredores
                        if (isNearConnection(x, platformY, room.connections, 2)) {
                            continue;
                        }

                        TiledMapTileLayer.Cell existingCell = collisionLayer.getCell(x, platformY);

                        if (existingCell != null && existingCell.getTile() != null) {
                            // No reemplazar escaleras
                            Object isLadder = existingCell.getTile().getProperties().get("ladder");
                            if (isLadder != null && (Boolean) isLadder) {
                                continue;
                            }

                            // No colocar sobre paredes
                            Object solidProperty = existingCell.getTile().getProperties().get("solid");
                            if (solidProperty != null && (Boolean) solidProperty) {
                                continue;
                            }
                        }

                        TiledMapTileLayer.Cell cell = new TiledMapTileLayer.Cell();
                        cell.setTile(platformTile);
                        collisionLayer.setCell(x, platformY, cell);
                    }
                }

                previousPlatformY = platformY;
                previousPlatformCenterX = platformCenterX;
            }
        }
    }

    private boolean isBlockingConnection(int tileX, int tileY, Array<BSPMapGenerator.Connection> connections) {
        for (BSPMapGenerator.Connection conn : connections) {
            // Verificar si la plataforma está directamente sobre/dentro de la conexión
            if (tileX >= conn.bounds.x && tileX < conn.bounds.x + conn.bounds.width &&
                tileY >= conn.bounds.y && tileY < conn.bounds.y + conn.bounds.height) {
                return true;
            }

            // Verificar si bloquea la entrada/salida vertical (±1 tile)
            if (conn.bounds.height > conn.bounds.width) { // Conexión vertical
                if (tileX >= conn.bounds.x - 1 && tileX <= conn.bounds.x + conn.bounds.width &&
                    (tileY == conn.bounds.y - 1 || tileY == conn.bounds.y + conn.bounds.height)) {
                    return true;
                }
            }

            // Verificar si bloquea la entrada/salida horizontal (±1 tile)
            if (conn.bounds.width > conn.bounds.height) { // Conexión horizontal
                if (tileY >= conn.bounds.y - 1 && tileY <= conn.bounds.y + conn.bounds.height &&
                    (tileX == conn.bounds.x - 1 || tileX == conn.bounds.x + conn.bounds.width)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isNearConnection(int tileX, int tileY, Array<BSPMapGenerator.Connection> connections, int margin) {
        for (BSPMapGenerator.Connection conn : connections) {
            // Expandir el área de la conexión con el margen
            int minX = (int) conn.bounds.x - margin;
            int maxX = (int) (conn.bounds.x + conn.bounds.width) + margin;
            int minY = (int) conn.bounds.y - margin;
            int maxY = (int) (conn.bounds.y + conn.bounds.height) + margin;

            // Verificar si está dentro del área expandida
            if (tileX >= minX && tileX <= maxX && tileY >= minY && tileY <= maxY) {
                return true;
            }
        }
        return false;
    }

    private boolean validateMapConnectivity() {
        if (cachedValidPositions.size < 2) return false;

        // Tomar punto inicial aleatorio
        Vector2 start = cachedValidPositions.first();
        Array<Vector2> visited = new Array<>();
        Array<Vector2> toVisit = new Array<>();
        toVisit.add(start);

        float tileSize = collisionLayer.getTileWidth();

        // Flood fill para encontrar todas las tiles conectadas
        while (toVisit.size > 0) {
            Vector2 current = toVisit.pop();
            if (visited.contains(current, false)) continue;

            visited.add(current);

            // Revisar vecinos (arriba, abajo, izquierda, derecha)
            Vector2[] neighbors = {
                new Vector2(current.x + tileSize, current.y),
                new Vector2(current.x - tileSize, current.y),
                new Vector2(current.x, current.y + tileSize),
                new Vector2(current.x, current.y - tileSize)
            };

            for (Vector2 neighbor : neighbors) {
                int tileX = (int) (neighbor.x / tileSize);
                int tileY = (int) (neighbor.y / tileSize);

                if (!isSolid(tileX, tileY) && !visited.contains(neighbor, false)) {
                    toVisit.add(neighbor);
                }
            }
        }

        // Si visitamos al menos el 80% de las posiciones válidas, el mapa es aceptable
        float coveragePercentage = visited.size / (float) cachedValidPositions.size;
        return coveragePercentage > 0.8f;
    }

    private void cacheValidPositions() {
        cachedValidPositions = new Array<>();
        tileWidth = collisionLayer.getTileWidth();
        tileHeight = collisionLayer.getTileHeight();
        for (int x = 0; x < collisionLayer.getWidth(); x++) {
            for (int y = 0; y < collisionLayer.getHeight(); y++) {
                if (!isSolid(x, y)) {
                    float pixelX = x * tileWidth + tileWidth / 2 - 10;
                    float pixelY = y * tileHeight + tileHeight / 2 - 10;
                    cachedValidPositions.add(new Vector2(pixelX, pixelY));
                }
            }
        }
        cachedValidPositions.shuffle();
    }

    private void loadPlayerAnimations() {
        // Crear sprite sheet simple (4x4 frames)
        playerSpriteSheet = createPlayerSpriteSheet();

        TextureRegion[][] tmp = TextureRegion.split(playerSpriteSheet, 32, 32);

        // Crear animaciones (4 frames por dirección)
        TextureRegion[] walkDownFrames = new TextureRegion[4];
        TextureRegion[] walkLeftFrames = new TextureRegion[4];
        TextureRegion[] walkRightFrames = new TextureRegion[4];
        TextureRegion[] walkUpFrames = new TextureRegion[4];

        for (int i = 0; i < 4; i++) {
            walkDownFrames[i] = tmp[0][i];
            walkLeftFrames[i] = tmp[1][i];
            walkRightFrames[i] = tmp[2][i];
            walkUpFrames[i] = tmp[3][i];
        }

        walkDown = new Animation<>(0.1f, walkDownFrames);
        walkLeft = new Animation<>(0.1f, walkLeftFrames);
        walkRight = new Animation<>(0.1f, walkRightFrames);
        walkUp = new Animation<>(0.1f, walkUpFrames);

        currentAnimation = walkDown;
    }

    private Texture createPlayerSpriteSheet() {
        // Crear sprite sheet simple de 128x128 (4x4 tiles de 32x32)
        int width = 128;
        int height = 128;
        com.badlogic.gdx.graphics.Pixmap pixmap = new com.badlogic.gdx.graphics.Pixmap(width, height,
            com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);

        // Dibujar 16 cuadrados de colores variados para simular animación
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                pixmap.setColor(0.2f + row * 0.15f, 0.3f + col * 0.15f, 0.8f, 1f);
                pixmap.fillRectangle(col * 32, row * 32, 30, 30);
            }
        }

        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    private Texture createColorTexture(int r, int g, int b) {
        com.badlogic.gdx.graphics.Pixmap pixmap = new com.badlogic.gdx.graphics.Pixmap(32, 32,
            com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
        pixmap.setColor(r / 255f, g / 255f, b / 255f, 1f);
        pixmap.fill();

        // Añadir borde para que se vea mejor
        pixmap.setColor(r / 255f * 0.7f, g / 255f * 0.7f, b / 255f * 0.7f, 1f);
        pixmap.drawRectangle(0, 0, 32, 32);

        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    private void spawnItems() {
        // Recopilar todas las posiciones válidas (tiles transitables)
        cacheValidPositions();

        // Verificar que hay suficientes posiciones válidas
        if (cachedValidPositions.size < 30) {
            Gdx.app.log("Warning", "No hay suficientes posiciones válidas para generar items");
            return;
        }

        // Generar 15 objetos de vida en posiciones aleatorias válidas
        for (int i = 0; i < 15; i++) {
            int randomIndex = (int) (Math.random() * cachedValidPositions.size);
            Vector2 pos = cachedValidPositions.removeIndex(randomIndex);
            items.add(new CollectableItem(pos.x, pos.y, CollectableItem.Type.HEALTH, healthItemTexture));
        }

        // Generar 15 objetos de puntos
        for (int i = 0; i < 15; i++) {
            int randomIndex = (int) (Math.random() * cachedValidPositions.size);
            Vector2 pos = cachedValidPositions.removeIndex(randomIndex);
            items.add(new CollectableItem(pos.x, pos.y, CollectableItem.Type.SCORE, scoreItemTexture));
        }
    }

    private void spawnTargets() {
        // Recopilar posiciones válidas (igual que en spawnItems)
        cacheValidPositions();

        if (cachedValidPositions.size < 10) {
            Gdx.app.log("Warning", "No hay suficientes posiciones válidas para generar objetivos");
            return;
        }

        // Generar 5 objetivos con rutas válidas
        for (int i = 0; i < 5; i++) {
            // Intentar hasta 10 veces encontrar una ruta válida
            boolean validPathFound = false;
            Vector2 start = null;
            Vector2 end = null;

            for (int attempt = 0; attempt < 10 && !validPathFound; attempt++) {
                int startIdx = (int) (Math.random() * cachedValidPositions.size);
                start = cachedValidPositions.get(startIdx);

                int endIdx = (int) (Math.random() * cachedValidPositions.size);
                end = cachedValidPositions.get(endIdx);

                // Verificar que no estén demasiado cerca ni demasiado lejos
                float distance = start.dst(end);
                if (distance > 100 && distance < 400) {
                    // Verificar que la ruta no atraviese paredes (muestreo cada 32 píxeles)
                    validPathFound = isPathClear(start, end);
                }
            }

            // Si no se encontró ruta válida después de 10 intentos, usar posiciones cercanas
            if (!validPathFound) {
                int startIdx = (int) (Math.random() * cachedValidPositions.size);
                start = cachedValidPositions.get(startIdx);
                // Buscar punto cercano en la misma habitación (radio de 3 tiles)
                end = findNearbyValidPosition(start, cachedValidPositions, tileWidth * 3);
            }

            targets.add(new MovingTarget(start.x, start.y, end.x, end.y, targetTexture));
        }
    }

    private boolean isPathClear(Vector2 start, Vector2 end) {
        float tileWidth = collisionLayer.getTileWidth();
        float tileHeight = collisionLayer.getTileHeight();

        // Calcular número de puntos a verificar (cada 32 píxeles)
        float distance = start.dst(end);
        int steps = Math.max(2, (int) (distance / 32));

        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            float checkX = start.x + (end.x - start.x) * t;
            float checkY = start.y + (end.y - start.y) * t;

            // Convertir a coordenadas de tile
            int tileX = (int) (checkX / tileWidth);
            int tileY = (int) (checkY / tileHeight);

            // Si algún punto del camino está dentro de una pared, la ruta no es válida
            if (isSolid(tileX, tileY)) {
                return false;
            }
        }

        return true;
    }

    private Vector2 findNearbyValidPosition(Vector2 center, Array<Vector2> validPositions, float maxDistance) {
        // Buscar la posición válida más cercana dentro del radio máximo
        Vector2 closest = center;
        float minDist = Float.MAX_VALUE;

        for (Vector2 pos : validPositions) {
            float dist = pos.dst(center);
            if (dist > 50 && dist < maxDistance && dist < minDist) { // Mínimo 50 píxeles de separación
                closest = pos;
                minDist = dist;
            }
        }

        return closest;
    }

    @Override
    public void render(float delta) {
        stateTime += delta;

        // Limpiar pantalla
        Gdx.gl.glClearColor(0.1f, 0.1f, 0.15f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // Actualizar juego
        handleInput(delta);
        updatePlayer(delta);
        updateBullets(delta);
        updateTargets(delta);
        checkCollisions();
        updateHealth(delta);

        // Verificar fin de juego
        if (health <= 0) {
            game.setScreen(new GameOverScreen(game, score, (int) stateTime));
            dispose();
            return;
        }

        // Actualizar cámara para seguir al jugador
        camera.position.set(playerPosition.x + PLAYER_SIZE / 2, playerPosition.y + PLAYER_SIZE / 2, 0);

        // Limitar cámara a los bordes del mapa
        float mapWidth = collisionLayer.getWidth() * collisionLayer.getTileWidth();
        float mapHeight = collisionLayer.getHeight() * collisionLayer.getTileHeight();

        camera.position.x = Math.max(camera.viewportWidth / 2, Math.min(camera.position.x, mapWidth - camera.viewportWidth / 2));
        camera.position.y = Math.max(camera.viewportHeight / 2, Math.min(camera.position.y, mapHeight - camera.viewportHeight / 2));

        camera.update();

        // Renderizar mapa
        mapRenderer.setView(camera);
        mapRenderer.render();

        // Renderizar objetos
        game.batch.setProjectionMatrix(camera.combined);
        game.batch.begin();

        // Renderizar items
        for (CollectableItem item : items) {
            item.render(game.batch);
        }

        // Renderizar objetivos
        for (MovingTarget target : targets) {
            target.render(game.batch);
        }

        // Renderizar balas
        for (Bullet bullet : activeBullets) {
            bullet.render(game.batch);
        }

        // Renderizar jugador
        TextureRegion currentFrame = currentAnimation.getKeyFrame(stateTime, true);
        game.batch.draw(currentFrame, playerPosition.x, playerPosition.y, PLAYER_SIZE, PLAYER_SIZE);

        game.batch.end();

        // Renderizar HUD (sin proyección de cámara)
        game.batch.begin();
        game.font.draw(game.batch, "Vida: " + (int) health, 10, Gdx.graphics.getHeight() - 10);
        game.font.draw(game.batch, "Puntos: " + score, 10, Gdx.graphics.getHeight() - 40);
        game.font.draw(game.batch, "Tiempo: " + (int) stateTime + "s", 10, Gdx.graphics.getHeight() - 70);
        game.batch.end();
    }

    private void handleInput(float delta) {
        shootCooldown -= delta;

        tmpMovement.setZero();
        boolean isMoving = false;

        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            createMap();
            playerPosition.set(400, 300);
        }

        // Movimiento con teclas
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A)) {
            tmpMovement.x -= 1;
            currentDirection = Direction.LEFT;
            currentAnimation = walkLeft;
            isMoving = true;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) {
            tmpMovement.x += 1;
            currentDirection = Direction.RIGHT;
            currentAnimation = walkRight;
            isMoving = true;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W)) {
            tmpMovement.y += 1;
            currentDirection = Direction.UP;
            currentAnimation = walkUp;
            isMoving = true;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S)) {
            tmpMovement.y -= 1;
            currentDirection = Direction.DOWN;
            currentAnimation = walkDown;
            isMoving = true;
        }

        // Disparo
        if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE) && shootCooldown <= 0 && activeBullets.size < MAX_BULLETS) {
            shoot();
            shootCooldown = SHOOT_DELAY;
        }

        // Normalizar movimiento diagonal
        if (tmpMovement.len() > 0) {
            float playerSpeed = 150f;
            tmpMovement.nor().scl(playerSpeed * delta);

            // Intentar mover en X
            float newX = playerPosition.x + tmpMovement.x;
            if (canMoveTo(newX, playerPosition.y)) {
                playerPosition.x = newX;
            }

            // Intentar mover en Y
            float newY = playerPosition.y + tmpMovement.y;
            if (canMoveTo(playerPosition.x, newY)) {
                playerPosition.y = newY;
            }
        }
    }

    private boolean canMoveTo(float x, float y) {
        float tileWidth = collisionLayer.getTileWidth();
        float tileHeight = collisionLayer.getTileHeight();

        int leftTile = (int) (x / tileWidth);
        int rightTile = (int) ((x + COLLISION_SIZE) / tileWidth);
        int bottomTile = (int) (y / tileHeight);
        int topTile = (int) ((y + COLLISION_SIZE) / tileHeight);

        // Verificar límites del mapa
        if (leftTile < 0 || rightTile >= collisionLayer.getWidth() ||
            bottomTile < 0 || topTile >= collisionLayer.getHeight()) {
            return false; // Fuera del mapa = no se puede mover
        }

        // El jugador PUEDE moverse si NINGUNA esquina es sólida
        return !isSolid(leftTile, bottomTile) &&
            !isSolid(rightTile, topTile) &&
            !isSolid(leftTile, topTile) &&
            !isSolid(rightTile, bottomTile);
    }

    private boolean isSolid(int tileX, int tileY) {
        TiledMapTileLayer.Cell cell = collisionLayer.getCell(tileX, tileY);

        // Sin celda o sin tile = NO es sólido (espacio vacío transitable)
        if (cell == null || cell.getTile() == null) {
            return false;
        }

        // Verificar propiedad "solid"
        Object solidProperty = cell.getTile().getProperties().get("solid");

        // Si no tiene la propiedad, asumimos que NO es sólido
        if (solidProperty == null) {
            return false;
        }

        // Retornar el valor directo de la propiedad
        return (Boolean) solidProperty;
    }

    private void shoot() {
        Bullet bullet = bulletPool.obtain();

        Vector2 direction = new Vector2();
        switch (currentDirection) {
            case UP:
                direction.set(0, 1);
                break;
            case DOWN:
                direction.set(0, -1);
                break;
            case LEFT:
                direction.set(-1, 0);
                break;
            case RIGHT:
                direction.set(1, 0);
                break;
        }

        bullet.init(playerPosition.x + PLAYER_SIZE / 2, playerPosition.y + PLAYER_SIZE / 2,
            direction, bulletTexture);
        activeBullets.add(bullet);
    }

    private void updatePlayer(float delta) {
        // Centrar el rectángulo de colisión en el sprite visual
        float offset = (PLAYER_SIZE - COLLISION_SIZE) / 2;
        playerBounds.set(
            playerPosition.x + offset,
            playerPosition.y + offset,
            COLLISION_SIZE,
            COLLISION_SIZE
        );    }

    private void updateBullets(float delta) {
        for (int i = activeBullets.size - 1; i >= 0; i--) {
            Bullet bullet = activeBullets.get(i);
            bullet.update(delta);

            // Eliminar balas fuera de pantalla
            if (bullet.isOutOfBounds(camera)) {
                activeBullets.removeIndex(i);
                bulletPool.free(bullet);
            }
        }
    }

    private void updateTargets(float delta) {
        for (MovingTarget target : targets) {
            target.update(delta);
        }
    }

    private void checkCollisions() {
        // Colisión con items
        for (int i = items.size - 1; i >= 0; i--) {
            CollectableItem item = items.get(i);
            if (Intersector.overlaps(playerBounds, item.getBounds())) {
                if (item.type == CollectableItem.Type.HEALTH) {
                    float maxHealth = 100f;
                    health = Math.min(health + 20, maxHealth);
                } else {
                    score += 10;
                }
                items.removeIndex(i);
            }
        }

        // Colisión balas con objetivos
        for (int i = activeBullets.size - 1; i >= 0; i--) {
            Bullet bullet = activeBullets.get(i);
            for (int j = targets.size - 1; j >= 0; j--) {
                MovingTarget target = targets.get(j);
                if (Intersector.overlaps(bullet.getBounds(), target.getBounds())) {
                    activeBullets.removeIndex(i);
                    bulletPool.free(bullet);
                    targets.removeIndex(j);
                    score += 50;
                    break;
                }
            }
        }

        // Colisión con objetivos
        for (MovingTarget target : targets) {
            if (Intersector.overlaps(playerBounds, target.getBounds())) {
                health -= 10;
            }
        }
    }

    private void updateHealth(float delta) {
        // Vida que se pierde por segundo
        float healthDecayRate = 2f;
        health -= healthDecayRate * delta;
        health = Math.max(0, health);
    }

    @Override
    public void resize(int width, int height) {
        camera.viewportWidth = width;
        camera.viewportHeight = height;
        camera.update();
    }

    @Override
    public void dispose() {
        map.dispose();
        mapRenderer.dispose();
        playerSpriteSheet.dispose();
        healthItemTexture.dispose();
        scoreItemTexture.dispose();
        bulletTexture.dispose();
        targetTexture.dispose();
        wallTexture.dispose();
        floorTexture.dispose();
        doorTexture.dispose();
        ladderTexture.dispose();
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void hide() {
    }

    // Clases internas
    private static class CollectableItem {
        enum Type {HEALTH, SCORE}

        Vector2 position;
        Type type;
        Sprite sprite;
        Rectangle bounds;

        CollectableItem(float x, float y, Type type, Texture texture) {
            this.position = new Vector2(x, y);
            this.type = type;
            this.sprite = new Sprite(texture);
            this.sprite.setSize(20, 20);
            this.sprite.setPosition(x, y);
            this.bounds = new Rectangle(x, y, 20, 20);
        }

        void render(com.badlogic.gdx.graphics.g2d.SpriteBatch batch) {
            sprite.draw(batch);
        }

        Rectangle getBounds() {
            return bounds;
        }
    }

    private static class Bullet {
        Vector2 position;
        Vector2 direction;
        float speed = 400f;
        Sprite sprite;
        Rectangle bounds;

        void init(float x, float y, Vector2 dir, Texture texture) {
            position = new Vector2(x, y);
            direction = dir.cpy();
            sprite = new Sprite(texture);
            sprite.setSize(8, 8);
            bounds = new Rectangle(x, y, 8, 8);
        }

        void update(float delta) {
            position.add(direction.x * speed * delta, direction.y * speed * delta);
            sprite.setPosition(position.x, position.y);
            bounds.set(position.x, position.y, 8, 8);
        }

        void render(com.badlogic.gdx.graphics.g2d.SpriteBatch batch) {
            sprite.draw(batch);
        }

        boolean isOutOfBounds(OrthographicCamera camera) {
            return position.x < camera.position.x - camera.viewportWidth ||
                position.x > camera.position.x + camera.viewportWidth ||
                position.y < camera.position.y - camera.viewportHeight ||
                position.y > camera.position.y + camera.viewportHeight;
        }

        Rectangle getBounds() {
            return bounds;
        }
    }

    private static class BulletPool extends Pool<Bullet> {
        public BulletPool() {
            super(20, 50); // initial, max
        }

        @Override
        protected Bullet newObject() {
            return new Bullet();
        }
    }

    private static class MovingTarget {
        Vector2 position;
        Vector2 startPos;
        Vector2 endPos;
        float speed = 50f;
        boolean movingToEnd = true;
        Sprite sprite;
        Rectangle bounds;

        MovingTarget(float startX, float startY, float endX, float endY, Texture texture) {
            position = new Vector2(startX, startY);
            startPos = new Vector2(startX, startY);
            endPos = new Vector2(endX, endY);
            sprite = new Sprite(texture);
            sprite.setSize(24, 24);
            sprite.setPosition(startX, startY);
            bounds = new Rectangle(startX, startY, 24, 24);
        }

        void update(float delta) {
            Vector2 target = movingToEnd ? endPos : startPos;
            Vector2 direction = target.cpy().sub(position).nor();

            position.add(direction.scl(speed * delta));

            if (position.dst(target) < 5) {
                movingToEnd = !movingToEnd;
            }

            sprite.setPosition(position.x, position.y);
            bounds.set(position.x, position.y, 24, 24);
        }

        void render(com.badlogic.gdx.graphics.g2d.SpriteBatch batch) {
            sprite.draw(batch);
        }

        Rectangle getBounds() {
            return bounds;
        }
    }
}
