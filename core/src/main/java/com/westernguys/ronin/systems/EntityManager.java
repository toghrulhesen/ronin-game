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

        resolvePlayerPush(delta, player, collisionRects);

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

    private static final float ENEMY_PUSH_SPEED = 200f; // px/saniyə — yumşaq, tədricən itələmə
    private static final float LANDING_TOLERANCE = 14f; // ayağın enemy başının nə qədər aşağısına qədər "üstdən" sayılır

    private void resolvePlayerPush(float delta, Player player, Array<Rectangle> collisionRects) {
        if (player.isWallGrabbing()) return; // wall-grab/mantle zamanı toxunmuruq

        for (Enemy e : enemies) {
            if (e.isDead()) continue;
            Rectangle pBounds = player.getBounds();
            Rectangle eBounds = e.getBounds();
            if (!pBounds.overlaps(eBounds)) continue;

            float playerCenterX = pBounds.x + pBounds.width / 2f;
            float playerBottom = pBounds.y;
            float enemyTop = eBounds.y + eBounds.height;

            // Overlap nisbəti əvəzinə, ayaq-baş mövqeyinə baxırıq — sürətli düşmələrdə
            // (böyük delta/velocity) daha etibarlıdır, "tunelləmə" olmur
            boolean landingFromAbove = !player.isOnGround() && playerBottom >= enemyTop - LANDING_TOLERANCE;

            if (landingFromAbove) {
                float overlapX = Math.min(pBounds.x + pBounds.width, eBounds.x + eBounds.width)
                    - Math.max(pBounds.x, eBounds.x);
                float pushAmount = Math.min(overlapX, ENEMY_PUSH_SPEED * delta);
                e.pushAwayFrom(playerCenterX, pushAmount, collisionRects);
                player.preventSinkingInto(enemyTop);
            } else {
                // Yandan toqquşma (yerdə ya da havada) — enemy divar kimi bloklayır
                player.blockHorizontally(eBounds);
            }
        }
    }

    public void dispose() {
        for (Enemy enemy : enemies) {
            enemy.dispose();
        }
        Shuriken.disposeShared();
    }
}
