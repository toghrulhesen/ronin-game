package com.westernguys.ronin.screens;

import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.westernguys.ronin.RoninGame;
import com.westernguys.ronin.entities.Enemy;
import com.westernguys.ronin.entities.Player;
import com.westernguys.ronin.systems.CombatSystem;
import com.westernguys.ronin.systems.EntityManager;
import com.westernguys.ronin.ui.HudRenderer;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;

public class GameScreen implements Screen {

    private final RoninGame game;
    private ShapeRenderer shapeRenderer;
    private OrthographicCamera camera;
    private Viewport viewport;
    private Player player;

    public static final float VIRTUAL_WIDTH = 800;
    public static final float VIRTUAL_HEIGHT = 480;

    //Enemy
    private EntityManager entityManager;
    private CombatSystem combatSystem;

    //UI
    private OrthographicCamera uiCamera;

    //design
    private TiledMap tiledMap;
    private OrthogonalTiledMapRenderer mapRenderer;

    //Cismlərə təmas
    private Array<Rectangle> collisionRects;

    private SpriteBatch spriteBatch;

    //shuriken
    private HudRenderer hudRenderer;

    //assassinate prompt
    private BitmapFont assassinateFont;


    private String levelFileName;
    private float playerStartX;
    private float playerStartY;

    public GameScreen(RoninGame game, String levelFileName, float playerStartX, float playerStartY) {
        this.game = game;
        this.levelFileName = levelFileName;
        this.playerStartX = playerStartX;
        this.playerStartY = playerStartY;
    }

    @Override
    public void show() {
        shapeRenderer = new ShapeRenderer();
        spriteBatch = new SpriteBatch();
        combatSystem = new CombatSystem();

        assassinateFont = new BitmapFont();
        assassinateFont.setColor(1f, 0.2f, 0.2f, 1f);
        assassinateFont.getData().setScale(1f);

        //shuriken
        hudRenderer = new HudRenderer(VIRTUAL_WIDTH, VIRTUAL_HEIGHT);

        //UI camera
        uiCamera = new OrthographicCamera();
        uiCamera.setToOrtho(false, VIRTUAL_WIDTH, VIRTUAL_HEIGHT);

        //design
        tiledMap = new TmxMapLoader().load(levelFileName);
        mapRenderer = new OrthogonalTiledMapRenderer(tiledMap);

        camera = new OrthographicCamera();
        viewport = new FitViewport(VIRTUAL_WIDTH, VIRTUAL_HEIGHT, camera);
        camera.position.set(100, 100, 0);

        player = new Player(playerStartX, playerStartY);

        //Enemy
        entityManager = new EntityManager();
        entityManager.addEnemy(new Enemy(1400, 320));
        //entityManager.addEnemy(new Enemy(1368, 448));


        collisionRects = new Array<>();
        TiledMapTileLayer groundLayer = (TiledMapTileLayer) tiledMap.getLayers().get("Tile Layer 1");
        float tileWidth = groundLayer.getTileWidth();
        float tileHeight = groundLayer.getTileHeight();

        //Cismlərə təmas
        for (int tx = 0; tx < groundLayer.getWidth(); tx++) {
            for (int ty = 0; ty < groundLayer.getHeight(); ty++) {
                TiledMapTileLayer.Cell cell = groundLayer.getCell(tx, ty);
                if (cell != null) {
                    collisionRects.add(new Rectangle(tx * tileWidth, ty * tileHeight, tileWidth, tileHeight));
                }
            }
        }

    }

    @Override
    public void render(float rawDelta) {

        //Player dead screen
        if (player.isDead()) {
            game.setScreen(new GameOverScreen(game));
            return;
        }

        // İlk frame-lərdə asset yüklənməsi/lag səbəbindən yaranan nəhəng delta sıçrayışlarının
        // qarşısını alırıq (əks halda fizika bir addımda player-i döşəmədən keçirə bilər)
        float delta = Math.min(rawDelta, 1f / 30f);

        player.update(delta, collisionRects);

        entityManager.updateAll(delta, player, collisionRects);

        // Assassinate hədəfini, bu frame-in SON (itələmə/düzəlişdən sonrakı) mövqeyinə görə hesablayırıq
        combatSystem.prepareFrame(delta, player, entityManager);

        // Kamera Player-i yumşaq şəkildə izləsin

        // Kamera Player-i yumşaq şəkildə izləsin
        float targetX = player.getX() + 16;
        float targetY = player.getY() + 16;
        camera.position.x += (targetX - camera.position.x) * 5f * delta;
        camera.position.y += (targetY - camera.position.y) * 5f * delta;

        ScreenUtils.clear(0.1f, 0.1f, 0.1f, 1f);

        camera.update();
        mapRenderer.setView(camera);
        mapRenderer.render();

// --- SPRITE-lar (Player, Enemy, Shuriken) ---
        spriteBatch.setProjectionMatrix(camera.combined);
        spriteBatch.begin();
        player.render(spriteBatch);
        entityManager.renderSprites(spriteBatch);

        Enemy assassinateTarget = combatSystem.getAssassinateTarget();
        if (assassinateTarget != null) {
            GlyphLayout layout = new GlyphLayout(assassinateFont, "ASSASSINATE");
            float promptX = assassinateTarget.getBounds().x + 16 - layout.width / 2f;
            float promptY = assassinateTarget.getBounds().y + 70;
            assassinateFont.draw(spriteBatch, layout, promptX, promptY);
        }

        spriteBatch.end();

// --- Enemy health bar-ları (dünya koordinatında) ---
        shapeRenderer.setProjectionMatrix(camera.combined);
        entityManager.renderHealthBars(shapeRenderer);

        // --- Debug: assassinate zonaları (F3 ilə aç/bağla) ---
        if (Gdx.input.isKeyJustPressed(Input.Keys.F3)) {
            combatSystem.toggleDebug();
        }
        combatSystem.renderDebug(shapeRenderer, player, entityManager.getEnemies());

        // --- Toqquşma / döyüş məntiqi ---
        combatSystem.update(player, entityManager);

        hudRenderer.render(shapeRenderer, spriteBatch, uiCamera, player);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height);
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

    @Override
    public void dispose() {
        shapeRenderer.dispose();
        tiledMap.dispose();
        mapRenderer.dispose();

        spriteBatch.dispose();
        player.dispose();

        entityManager.dispose();

        hudRenderer.dispose();
        assassinateFont.dispose();
    }
}
