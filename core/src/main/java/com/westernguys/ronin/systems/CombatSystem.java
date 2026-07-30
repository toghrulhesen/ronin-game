package com.westernguys.ronin.systems;

import com.badlogic.gdx.utils.Array;
import com.westernguys.ronin.entities.Enemy;
import com.westernguys.ronin.entities.Player;
import com.westernguys.ronin.entities.Shuriken;

public class CombatSystem {
    private Array<Enemy> hitThisAttack = new Array<>();
    private Enemy assassinateTarget = null;
    private float assassinateBufferTimer = 0;
    private static final float ASSASSINATE_BUFFER_DURATION = 0.25f; // "tutmaq" üçün əlavə vaxt

    public void prepareFrame(float delta, Player player, EntityManager entityManager) {
        Enemy target = findAssassinationTarget(player, entityManager.getEnemies());

        if (target != null) {
            assassinateTarget = target;
            assassinateBufferTimer = ASSASSINATE_BUFFER_DURATION; // hər dəfə şərt ödəndikdə "buffer" təzələnir
        } else if (assassinateBufferTimer > 0) {
            assassinateBufferTimer -= delta;
        }

        if (assassinateTarget != null && assassinateTarget.isDead()) {
            assassinateTarget = null;
            assassinateBufferTimer = 0;
        }

        player.setAssassinateAvailable(assassinateBufferTimer > 0 && assassinateTarget != null);
    }

    public Enemy getAssassinateTarget() {
        return assassinateTarget;
    }

    public void update(Player player, EntityManager entityManager) {
        handlePlayerAttack(player, entityManager.getEnemies());
        handleEnemyAttacks(player, entityManager.getEnemies());
        handleShurikenHits(entityManager.getShurikens(), entityManager.getEnemies());
        handleParry(player, entityManager.getEnemies());
        handleAssassinate(player);
    }

    private void handlePlayerAttack(Player player, Array<Enemy> enemies) {
        if (player.consumeAttackJustStarted()) {
            hitThisAttack.clear();
        }

        if (player.isAttacking()) {
            for (Enemy enemy : enemies) {
                if (!enemy.isDead() && !hitThisAttack.contains(enemy, true)
                    && player.getAttackBounds().overlaps(enemy.getBounds())) {
                    enemy.takeDamage(50);
                    hitThisAttack.add(enemy);
                }
            }
        }
    }

    private void handleEnemyAttacks(Player player, Array<Enemy> enemies) {
        for (Enemy enemy : enemies) {
            if (!enemy.isDead() && enemy.isAttacking() && enemy.getAttackBounds().overlaps(player.getBounds())) {
                player.takeDamage(enemy.getAttackDamage());
            }
        }
    }

    private void handleShurikenHits(Array<Shuriken> shurikens, Array<Enemy> enemies) {
        for (Shuriken s : shurikens) {
            if (s.isActive()) {
                for (Enemy enemy : enemies) {
                    if (!enemy.isDead() && s.getBounds().overlaps(enemy.getBounds())) {
                        enemy.takeDamage(5);
                        s.deactivate();
                    }
                }
            }
        }
    }

    private void handleParry(Player player, Array<Enemy> enemies) {
        if (player.isParrying()) {
            for (Enemy enemy : enemies) {
                if (!enemy.isDead() && enemy.getBounds().overlaps(player.getBounds())) {
                    if (enemy.isAttacking()) {
                        enemy.applyPerfectParryStagger();
                    } else if (enemy.isWindingUp()) {
                        enemy.applyStagger();
                    }
                }
            }
        }
    }

    private void handleAssassinate(Player player) {
        if (player.consumeAssassinateJustStarted() && assassinateTarget != null && !assassinateTarget.isDead()) {
            assassinateTarget.assassinate();
            assassinateBufferTimer = 0;
            assassinateTarget = null;
        }
    }

    private boolean debugDraw = false;

    public void toggleDebug() {
        debugDraw = !debugDraw;
    }

    public void renderDebug(com.badlogic.gdx.graphics.glutils.ShapeRenderer shapeRenderer, Player player, Array<Enemy> enemies) {
        if (!debugDraw) return;

        shapeRenderer.begin(com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Line);

        // sarı — arxadan (backstab) assassinate zonası (hər enemy üçün)
        shapeRenderer.setColor(1, 1, 0, 1);
        for (Enemy enemy : enemies) {
            if (enemy.isDead()) continue;
            float cx = enemy.getBounds().x + enemy.getBounds().width / 2f;
            float cy = enemy.getBounds().y;
            shapeRenderer.rect(cx - 28, cy - 20, 56, 40);
        }

        // cyan — elevated/drop assassinate zonası (enemy üstü)
        shapeRenderer.setColor(0, 1, 1, 1);
        for (Enemy enemy : enemies) {
            if (enemy.isDead()) continue;
            float cx = enemy.getBounds().x + enemy.getBounds().width / 2f;
            float cy = enemy.getBounds().y;
            shapeRenderer.rect(cx - 35, cy + 10, 70, 246);
        }

        // magenta — ledge-top assassinate zonası (wall-grab zamanı, başının üstü)
        if (player.isWallGrabbing()) {
            shapeRenderer.setColor(1, 0, 1, 1);
            com.badlogic.gdx.math.Rectangle lz = player.getLedgeAssassinateBounds();
            shapeRenderer.rect(lz.x, lz.y, lz.width, lz.height);
        }

        shapeRenderer.end();
    }

    private Enemy findAssassinationTarget(Player player, Array<Enemy> enemies) {
        for (Enemy enemy : enemies) {
            if (enemy.isDead()) continue;

            float enemyCenterX = enemy.getBounds().x + enemy.getBounds().width / 2f;
            float enemyCenterY = enemy.getBounds().y;

            // A) Ledge-top — wall-grab edirsən, düşmən başının üstündəki blokdadır
            if (player.isWallGrabbing() && player.getLedgeAssassinateBounds().overlaps(enemy.getBounds())) {
                return enemy;
            }

            // B) Havadan (plunge) — YALNIZ düşərkən VƏ 50-256px arası yuxarıdan düşürsənsə
            float elevationAboveEnemy = player.getLastGroundY() - enemyCenterY;
            if (!player.isWallGrabbing() && !player.isOnGround() && player.getVelocityY() < 0
                && elevationAboveEnemy >= 50 && elevationAboveEnemy <= 256) {
                float dx = Math.abs(player.getX() - enemyCenterX);
                float dy = player.getY() - enemyCenterY;
                if (dx < 35 && dy > 10 && dy < 256) {
                    return enemy;
                }
            }

            // C) Arxadan — YALNIZ enemy səni görmürsə (unaware), üstəlik arxasındasan
            if (!player.isWallGrabbing() && enemy.isUnaware()) {
                float dx = player.getX() - enemyCenterX;
                float dy = Math.abs(player.getY() - enemyCenterY);
                boolean isBehind = (dx > 0 && enemy.getFacingDirection() < 0)
                    || (dx < 0 && enemy.getFacingDirection() > 0);
                if (Math.abs(dx) < 28 && dy < 20 && isBehind) {
                    return enemy;
                }
            }
        }
        return null;
    }
}

