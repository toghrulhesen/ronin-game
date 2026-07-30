package com.westernguys.ronin.systems;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.westernguys.ronin.entities.Enemy;
import com.westernguys.ronin.entities.Player;
import com.westernguys.ronin.entities.Shuriken;

public class EntityManager {
    private Array<Enemy> enemies = new Array<>();
    private Array<Shuriken> shurikens = new Array<>();

    public void addEnemy(Enemy enemy) {
        enemies.add(enemy);
    }

    public void updateAll(float delta, Player player, Array<Rectangle> collisionRects) {
        for (Enemy enemy : enemies) {
            enemy.update(delta, player.getX(), player.getY(), collisionRects);
        }

        if (player.consumeThrowJustStarted()) {
            float facing = player.isFacingRight() ? 1 : -1;
            shurikens.add(new Shuriken(player.getX() + 16, player.getY() + 16, facing));
        }

        for (Shuriken s : shurikens) {
            s.update(delta, collisionRects);
        }

        Array<Shuriken> inactive = new Array<>();
        for (Shuriken s : shurikens) {
            if (!s.isActive()) {
                inactive.add(s);
            }
        }
        shurikens.removeAll(inactive, true);
    }

    public void renderSprites(SpriteBatch batch) {
        for (Enemy enemy : enemies) {
            enemy.renderSprite(batch);
        }
        for (Shuriken s : shurikens) {
            s.render(batch);
        }
    }

    public void renderHealthBars(ShapeRenderer shapeRenderer) {
        for (Enemy enemy : enemies) {
            enemy.renderHealthBar(shapeRenderer);
        }
    }

    public Array<Enemy> getEnemies() {
        return enemies;
    }

    public Array<Shuriken> getShurikens() {
        return shurikens;
    }

    public void dispose() {
        for (Enemy enemy : enemies) {
            enemy.dispose();
        }
        Shuriken.disposeShared();
    }
}
