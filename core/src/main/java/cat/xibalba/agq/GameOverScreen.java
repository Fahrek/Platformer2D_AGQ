package cat.xibalba.agq;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;

public class GameOverScreen implements Screen {
    private final GameMain game;
    private OrthographicCamera camera;
    private final int finalScore;
    private final int survivalTime;
    private int highScore;

    public GameOverScreen(GameMain game, int score, int time) {
        this.game = game;
        this.finalScore = score;
        this.survivalTime = time;

        // Guardar y recuperar puntuación máxima
        Preferences prefs = Gdx.app.getPreferences("AdventureGamePrefs");
        highScore = prefs.getInteger("highScore", 0);

        if (finalScore > highScore) {
            highScore = finalScore;
            prefs.putInteger("highScore", highScore);
            prefs.flush();
        }
    }

    @Override
    public void show() {
        camera = new OrthographicCamera();
        camera.setToOrtho(false, 800, 600);
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.1f, 0.05f, 0.15f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        camera.update();
        game.batch.setProjectionMatrix(camera.combined);

        game.batch.begin();

        // Título
        game.font.getData().setScale(3f);
        game.font.draw(game.batch, "GAME OVER", 250, 500);

        // Resultados
        game.font.getData().setScale(2f);
        game.font.draw(game.batch, "Puntuacion Final: " + finalScore, 200, 400);
        game.font.draw(game.batch, "Tiempo Sobrevivido: " + survivalTime + "s", 200, 350);
        game.font.draw(game.batch, "Record: " + highScore, 200, 300);

        // Instrucciones
        game.font.getData().setScale(1.5f);
        game.font.draw(game.batch, "Presiona ENTER para jugar de nuevo", 150, 150);
        game.font.draw(game.batch, "Presiona ESC para salir", 200, 100);

        game.batch.end();

        // Reiniciar juego
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            game.setScreen(new GameScreen(game));
            dispose();
        }

        // Salir
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            Gdx.app.exit();
        }
    }

    @Override
    public void resize(int width, int height) {
        camera.viewportWidth = width;
        camera.viewportHeight = height;
        camera.update();
    }

    @Override
    public void dispose() {}

    @Override
    public void pause() {}

    @Override
    public void resume() {}

    @Override
    public void hide() {}
}
