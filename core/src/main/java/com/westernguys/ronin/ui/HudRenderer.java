package com.westernguys.ronin.ui;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.westernguys.ronin.entities.Player;
import com.westernguys.ronin.entities.Shuriken;

public class HudRenderer {
    private final float virtualWidth;
    private final float virtualHeight;
    private BitmapFont font;

    public HudRenderer(float virtualWidth, float virtualHeight) {
        this.virtualWidth = virtualWidth;
        this.virtualHeight = virtualHeight;
        font = new BitmapFont();
        font.getData().setScale(1.2f);
    }

    public void render(ShapeRenderer shapeRenderer, SpriteBatch spriteBatch,
                       OrthographicCamera uiCamera, Player player) {

        // --- Player health bar ---
        shapeRenderer.setProjectionMatrix(uiCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        float barWidth = 200;
        float barHeight = 20;
        float barX = 20;
        float barY = virtualHeight - 40;

        shapeRenderer.setColor(0.3f, 0.3f, 0.3f, 1);
        shapeRenderer.rect(barX, barY, barWidth, barHeight);

        float healthPercent = (float) player.getHealth() / player.getMaxHealth();
        shapeRenderer.setColor(0.8f, 0.1f, 0.1f, 1);
        shapeRenderer.rect(barX, barY, barWidth * healthPercent, barHeight);

        shapeRenderer.end();

        // --- Shuriken qutusunun çərçivəsi ---
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(1, 1, 1, 1);
        float boxSize = 36;
        float boxX = virtualWidth - boxSize - 20;
        float boxY = virtualHeight - boxSize - 16;
        shapeRenderer.rect(boxX, boxY, boxSize, boxSize);
        shapeRenderer.end();

        // --- Shuriken ikon + say ---
        spriteBatch.setProjectionMatrix(uiCamera.combined);
        spriteBatch.begin();

        String ammoText = "x" + player.getShurikenAmmo();
        GlyphLayout layout = new GlyphLayout(font, ammoText);
        font.draw(spriteBatch, layout, boxX - layout.width - 6, boxY + boxSize / 2f + layout.height / 2f);

        TextureRegion shurikenIcon = Shuriken.getIconFrame();
        spriteBatch.draw(shurikenIcon, boxX + 4, boxY + 4, boxSize - 8, boxSize - 8);

        spriteBatch.end();
    }

    public void dispose() {
        font.dispose();
    }
}
