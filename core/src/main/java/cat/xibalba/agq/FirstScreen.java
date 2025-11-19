package cat.xibalba.agq;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer.Cell;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;
import com.badlogic.gdx.utils.ScreenUtils;

public class FirstScreen extends InputAdapter implements ApplicationListener {
    /**
     * El personatge del jugador, té l'estat i l'hora d'estat,
     */
    static class Koala {
        static float WIDTH;
        static float HEIGHT;
        static float MAX_VELOCITY = 10f;
        static float JUMP_VELOCITY = 40f;
        static float DAMPING = 0.87f;

        enum State {
            Standing, Walking, Jumping
        }

        final Vector2 position = new Vector2();
        final Vector2 velocity = new Vector2();
        State state = State.Walking;
        float stateTime = 0;
        boolean facesRight = true;
        boolean grounded = false;
    }

    private TiledMap map;
    private OrthogonalTiledMapRenderer renderer;
    private OrthographicCamera camera;
    private Animation<TextureRegion> stand;
    private Animation<TextureRegion> walk;
    private Animation<TextureRegion> jump;
    private Koala koala;
    private final Pool<Rectangle> rectPool = new Pool<Rectangle>() {
        @Override
        protected Rectangle newObject() {
            return new Rectangle();
        }
    };
    private final Array<Rectangle> tiles = new Array<>();

    private static final float GRAVITY = -2.5f;

    private boolean debug = false;
    private ShapeRenderer debugRenderer;

    @Override
    public void create() {
        // carregueu els marcs de koala, dividiu-los i assigneu-los a animacions
        Texture koalaTexture = new Texture("koalio.png");
        TextureRegion[] regions = TextureRegion.split(koalaTexture, 18, 26)[0];
        stand = new Animation<>(0, regions[0]);
        jump = new Animation<>(0, regions[1]);
        walk = new Animation<>(0.15f, regions[2], regions[3], regions[4]);
        walk.setPlayMode(Animation.PlayMode.LOOP_PINGPONG);

        // esbrineu l'amplada i l'alçada del coala per a la col·lisió
        // detecció i renderització mitjançant la conversió d'un píxel de fotogrames koala
        // mida en unitats mundials (1 unitat == 16 píxels)
        Koala.WIDTH = 1 / 16f * regions[0].getRegionWidth();
        Koala.HEIGHT = 1 / 16f * regions[0].getRegionHeight();

        // carregar el mapa, establir l'escala de la unitat a 1/16 (1 unitat == 16 píxels)
        map = new TmxMapLoader().load("level1.tmx");
        renderer = new OrthogonalTiledMapRenderer(map, 1 / 16f);

        // crear una càmera ortogràfica, ens mostra 30x20 unitats del món
        camera = new OrthographicCamera();
        camera.setToOrtho(false, 30, 20);
        camera.update();

        // crear el Koala que volem moure pel món
        koala = new Koala();
        koala.position.set(20, 20);

        debugRenderer = new ShapeRenderer();
    }

    @Override
    public void render() {
        // esborra la pantalla
        ScreenUtils.clear(0.7f, 0.7f, 1.0f, 1);

        // obtenir l'hora delta
        float deltaTime = Gdx.graphics.getDeltaTime();

        // actualitzar el koala (entrada del procés, detecció de col·lisions, actualització de la posició)
        updateKoala(deltaTime);

        // deixeu que la càmera segueixi el coala, només en l'eix X
        camera.position.x = koala.position.x;
        camera.update();

        // establiu la vista TiledMapRenderer en funció del que
        // la càmera veu i representa el mapa
        renderer.setView(camera);
        renderer.render();

        // representa el coala
        renderKoala(deltaTime);

        // renderitzar rectangles de depuració
        if (debug) renderDebug();
    }

    private void updateKoala(float deltaTime) {
        if (deltaTime == 0) return;

        if (deltaTime > 0.1f)
            deltaTime = 0.1f;

        koala.stateTime += deltaTime;

        // comproveu l'entrada i apliqueu-lo a la velocitat i l'estat
        if ((Gdx.input.isKeyPressed(Keys.SPACE) || isTouched(0.5f, 1)) && koala.grounded) {
            koala.velocity.y += Koala.JUMP_VELOCITY;
            koala.state = Koala.State.Jumping;
            koala.grounded = false;
        }

        if (Gdx.input.isKeyPressed(Keys.LEFT) || Gdx.input.isKeyPressed(Keys.A) || isTouched(0, 0.25f)) {
            koala.velocity.x = -Koala.MAX_VELOCITY;
            if (koala.grounded) koala.state = Koala.State.Walking;
            koala.facesRight = false;
        }

        if (Gdx.input.isKeyPressed(Keys.RIGHT) || Gdx.input.isKeyPressed(Keys.D) || isTouched(0.25f, 0.5f)) {
            koala.velocity.x = Koala.MAX_VELOCITY;
            if (koala.grounded) koala.state = Koala.State.Walking;
            koala.facesRight = true;
        }

        if (Gdx.input.isKeyJustPressed(Keys.B))
            debug = !debug;

        // aplicar la gravetat si estem caient
        koala.velocity.add(0, GRAVITY);

        // fixa la velocitat al màxim, només en l'eix x
        koala.velocity.x = MathUtils.clamp(koala.velocity.x,
            -Koala.MAX_VELOCITY, Koala.MAX_VELOCITY);

        // Si la velocitat és < 1, poseu-la a 0 i l'estat a Dempeus
        if (Math.abs(koala.velocity.x) < 1) {
            koala.velocity.x = 0;
            if (koala.grounded) koala.state = Koala.State.Standing;
        }

        // multiplicar pel temps delta perquè sabem fins on anem
        // en aquest marc
        koala.velocity.scl(deltaTime);

        // realitzar la detecció i resposta de col·lisions, a cada eix, per separat
        // si el coala es mou cap a la dreta, comproveu les fitxes a la dreta de la seva
        // vora del quadre delimitador dret, en cas contrari, marqueu els de l'esquerra
        Rectangle koalaRect = rectPool.obtain();
        koalaRect.set(koala.position.x, koala.position.y, Koala.WIDTH, Koala.HEIGHT);
        int startX, startY, endX, endY;
        if (koala.velocity.x > 0) {
            startX = endX = (int) (koala.position.x + Koala.WIDTH + koala.velocity.x);
        } else {
            startX = endX = (int) (koala.position.x + koala.velocity.x);
        }
        startY = (int) (koala.position.y);
        endY = (int) (koala.position.y + Koala.HEIGHT);
        getTiles(startX, startY, endX, endY, tiles);
        koalaRect.x += koala.velocity.x;
        for (Rectangle tile : tiles) {
            if (koalaRect.overlaps(tile)) {
                koala.velocity.x = 0;
                break;
            }
        }
        koalaRect.x = koala.position.x;

        // si el coala es mou cap amunt, comproveu les fitxes a la part superior
        // vora superior de la caixa delimitadora, en cas contrari, marqueu les de la part inferior
        if (koala.velocity.y > 0) {
            startY = endY = (int) (koala.position.y + Koala.HEIGHT + koala.velocity.y);
        } else {
            startY = endY = (int) (koala.position.y + koala.velocity.y);
        }
        startX = (int) (koala.position.x);
        endX = (int) (koala.position.x + Koala.WIDTH);
        getTiles(startX, startY, endX, endY, tiles);
        koalaRect.y += koala.velocity.y;
        for (Rectangle tile : tiles) {
            if (koalaRect.overlaps(tile)) {
                // de fet, reiniciem la posició y del koala aquí
                // doncs està just a sota/a sobre de la rajola amb la qual hem xocat
                // això elimina el rebot :)
                if (koala.velocity.y > 0) {
                    koala.position.y = tile.y - Koala.HEIGHT;
                    // toquem un bloc saltant cap amunt, destruïm-lo!
                    TiledMapTileLayer layer = (TiledMapTileLayer) map.getLayers().get("walls");
                    layer.setCell((int) tile.x, (int) tile.y, null);
                } else {
                    koala.position.y = tile.y + tile.height;
                    // si toquem a terra, marca'ns com a terra per poder saltar
                    koala.grounded = true;
                }
                koala.velocity.y = 0;
                break;
            }
        }
        rectPool.free(koalaRect);

        // desescalar la velocitat pel temps delta invers i establir
        // l'última posició
        koala.position.add(koala.velocity);
        koala.velocity.scl(1 / deltaTime);

        // Apliqueu amortiment a la velocitat a l'eix x perquè no ho fem
        // caminar infinitament un cop es prem una tecla
        koala.velocity.x *= Koala.DAMPING;
    }

    private boolean isTouched(float startX, float endX) {
        // Comproveu les entrades tàctils entre startX i endX
        // startX/endX es donen entre 0 (bord esquerre de la pantalla) i 1 (bord dret de la pantalla)
        for (int i = 0; i < 2; i++) {
            float x = Gdx.input.getX(i) / (float) Gdx.graphics.getBackBufferWidth();
            if (Gdx.input.isTouched(i) && (x >= startX && x <= endX)) {
                return true;
            }
        }
        return false;
    }

    private void getTiles(int startX, int startY, int endX, int endY, Array<Rectangle> tiles) {
        TiledMapTileLayer layer = (TiledMapTileLayer) map.getLayers().get("walls");
        rectPool.freeAll(tiles);
        tiles.clear();
        for (int y = startY; y <= endY; y++) {
            for (int x = startX; x <= endX; x++) {
                Cell cell = layer.getCell(x, y);
                if (cell != null) {
                    Rectangle rect = rectPool.obtain();
                    rect.set(x, y, 1, 1);
                    tiles.add(rect);
                }
            }
        }
    }

    private void renderKoala(float deltaTime) {
        // basat en l'estat del coala, obteniu el marc d'animació
        TextureRegion frame = null;
        switch (koala.state) {
            case Standing:
                frame = stand.getKeyFrame(koala.stateTime);
                break;
            case Walking:
                frame = walk.getKeyFrame(koala.stateTime);
                break;
            case Jumping:
                frame = jump.getKeyFrame(koala.stateTime);
                break;
        }

        // dibuixa el coala, en funció de la velocitat actual
        // a l'eix x, dibuixa el coala mirant cap a la dreta
        // o a l'esquerra
        Batch batch = renderer.getBatch();
        batch.begin();
        if (koala.facesRight) {
            batch.draw(frame, koala.position.x, koala.position.y, Koala.WIDTH, Koala.HEIGHT);
        } else {
            batch.draw(frame, koala.position.x + Koala.WIDTH, koala.position.y, -Koala.WIDTH, Koala.HEIGHT);
        }
        batch.end();
    }

    private void renderDebug() {
        debugRenderer.setProjectionMatrix(camera.combined);
        debugRenderer.begin(ShapeType.Line);

        debugRenderer.setColor(Color.RED);
        debugRenderer.rect(koala.position.x, koala.position.y, Koala.WIDTH, Koala.HEIGHT);

        debugRenderer.setColor(Color.YELLOW);
        TiledMapTileLayer layer = (TiledMapTileLayer) map.getLayers().get("walls");
        for (int y = 0; y <= layer.getHeight(); y++) {
            for (int x = 0; x <= layer.getWidth(); x++) {
                Cell cell = layer.getCell(x, y);
                if (cell != null) {
                    if (camera.frustum.boundsInFrustum(x + 0.5f, y + 0.5f, 0, 1, 1, 0))
                        debugRenderer.rect(x, y, 1, 1);
                }
            }
        }
        debugRenderer.end();
    }

    @Override
    public void dispose() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void resize(int width, int height) {
        // Si la finestra es minimitza en una plataforma d'escriptori (LWJGL3), l'amplada i l'alçada són 0, la qual cosa causa problemes.
        // En aquest cas, no canviem la mida de res i esperem que la finestra tingui una mida normal abans d'actualitzar.
        if (width <= 0 || height <= 0) return;

        // Canvia la mida de la pantalla aquí. Els paràmetres representen la mida de la nova finestra.
    }

    @Override
    public void pause() {
    }
}
