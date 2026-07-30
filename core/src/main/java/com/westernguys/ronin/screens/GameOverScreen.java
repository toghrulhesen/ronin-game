package com.westernguys.ronin.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.westernguys.ronin.RoninGame;

public class GameOverScreen implements Screen {
    private final RoninGame game;
    private SpriteBatch batch;
    private BitmapFont font;
    private OrthographicCamera camera;
    private Viewport viewport;

    public static final float VIRTUAL_WIDTH = 800;
    public static final float VIRTUAL_HEIGHT = 480;

    public GameOverScreen(RoninGame game) {
        this.game = game;
    }

    @Override
    public void show() {
        batch = new SpriteBatch();
        font = new BitmapFont();
        font.getData().setScale(1.5f);

        camera = new OrthographicCamera();
        viewport = new FitViewport(VIRTUAL_WIDTH, VIRTUAL_HEIGHT, camera);
        camera.position.set(VIRTUAL_WIDTH / 2, VIRTUAL_HEIGHT / 2, 0);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0.2f, 0f, 0f, 1f); // tünd qırmızı fon

        camera.update();
        batch.setProjectionMatrix(camera.combined);

        GlyphLayout titleLayout = new GlyphLayout(font, "YOU DIED");
        GlyphLayout hintLayout = new GlyphLayout(font, "Press R to restart");

        batch.begin();
        font.draw(batch, titleLayout, VIRTUAL_WIDTH / 2 - titleLayout.width / 2, VIRTUAL_HEIGHT / 2 + 60);
        font.draw(batch, hintLayout, VIRTUAL_WIDTH / 2 - hintLayout.width / 2, VIRTUAL_HEIGHT / 2);
        batch.end();

        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            game.setScreen(new GameScreen(game, "level1.tmx", 512, 320));
        }
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height);
    }

    @Override
    public void pause() {}

    @Override
    public void resume() {}

    @Override
    public void hide() {}

    @Override
    public void dispose() {
        batch.dispose();
        font.dispose();
    }
}
