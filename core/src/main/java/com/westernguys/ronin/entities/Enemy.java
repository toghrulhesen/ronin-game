package com.westernguys.ronin.entities;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.westernguys.ronin.util.AssetIndex;

import java.util.Arrays;

public class Enemy {
    private float x, y;
    private static final float WIDTH = 32;
    private static final float HEIGHT = 32;

    private int maxHealth = 100;
    private int health = maxHealth;
    private boolean isDead = false;

    private float speed = 80;
    private float detectionRange = 250;
    private float facingDirection = -1; // başlanğıcda sola baxsın (sənə tərəf)
    private boolean isMoving = false;
    private boolean isAlerted = false; // player-i hələ görməyib (unaware)
    private float verticalDetectionRange = 40; // bu hündürlük fərqindən çox olan player "görünmür"

    private boolean isWindingUp = false;
    private float windupTimer = 0;
    private float windupDuration = 0.5f;

    private boolean isAttacking = false;
    private float attackTimer = 0;
    private float attackDuration = 0.2f;

    private float attackRange = 40;
    private int attackDamage = 20;

    private boolean isStaggered = false;
    private float staggerTimer = 0;
    private float staggerDuration = 1f;
    private boolean isVulnerable = false;

    private boolean isHurt = false;
    private float hurtStateTime = 0;

    // --- Animasiya ---
    private Animation<TextureRegion> idleAnim;
    private Animation<TextureRegion> runAnim;
    private Animation<TextureRegion> attackAnim;
    private Animation<TextureRegion> attentionAnim;
    private Animation<TextureRegion> defendAnim;
    private Animation<TextureRegion> hurtAnim;
    private Animation<TextureRegion> dieAnim;
    private float stateTime = 0;
    private Array<Texture> loadedTextures = new Array<>();
    private Array<TextureRegion> dieFrames;
    private float dieFrameDuration = 0.15f;

    private float dieStateTime = 0;

    public Enemy(float x, float y) {
        this.x = x;
        this.y = y;

        idleAnim = loadAnimation("enemy/idle", 0.2f);
        runAnim = loadAnimation("enemy/run", 0.1f);
        attackAnim = loadAnimation("enemy/attack", 0.05f);
        attentionAnim = loadAnimation("enemy/attention", 0.08f);
        defendAnim = loadAnimation("enemy/defend", 0.15f);
        hurtAnim = loadAnimation("enemy/hurt", 0.1f);
        dieAnim = loadAnimation("enemy/die", 0.15f);
        dieFrames = loadFrames("enemy/die");
    }

    private Animation<TextureRegion> loadAnimation(String folderPath, float frameDuration) {
        Array<String> paths = AssetIndex.pngFilesInFolder(folderPath);

        Array<TextureRegion> frames = new Array<>();
        for (String path : paths) {
            Texture tex = new Texture(Gdx.files.internal(path));
            loadedTextures.add(tex);
            frames.add(new TextureRegion(tex));
        }
        return new Animation<>(frameDuration, frames, Animation.PlayMode.LOOP);
    }

    private Array<TextureRegion> loadFrames(String folderPath) {
        Array<String> paths = AssetIndex.pngFilesInFolder(folderPath);

        Array<TextureRegion> frames = new Array<>();
        for (String path : paths) {
            Texture tex = new Texture(Gdx.files.internal(path));
            loadedTextures.add(tex);
            frames.add(new TextureRegion(tex));
        }
        return frames;
    }

    public void update(float delta, float playerX, float playerY, Array<Rectangle> collisionRects) {

        if (isDead) return;
        //if (true) return; // MÜVƏQQƏTİ TEST — Düşmənlər donur
        stateTime += delta;
        isMoving = false;

        if (isHurt) {
            hurtStateTime += delta;
            if (hurtStateTime > hurtAnim.getAnimationDuration()) {
                isHurt = false;
            }
        }

        if (isStaggered) {
            staggerTimer -= delta;
            if (staggerTimer <= 0) {
                isStaggered = false;
            }
            return;
        }

        float distance = playerX - x;
        float absDistance = Math.abs(distance);
        float verticalDistance = Math.abs(playerY - y);
        boolean canSensePlayer = verticalDistance <= verticalDetectionRange
            && hasLineOfSight(playerX + 16, playerY + 16, collisionRects);

        if (!isAlerted) {
            if (absDistance < detectionRange && canSensePlayer) {
                isAlerted = true; // indi səni görür
            } else {
                return; // hələ xəbərsizdir və ya hündürlük fərqi böyükdür
            }
        }

        facingDirection = distance > 0 ? 1 : -1;

        if (isAttacking) {
            attackTimer -= delta;
            if (attackTimer <= 0) {
                isAttacking = false;
            }
            return;
        }

        if (isWindingUp) {
            windupTimer -= delta;
            if (windupTimer <= 0) {
                isWindingUp = false;
                isAttacking = true;
                attackTimer = attackDuration;
            }
            return;
        }

        if (!canSensePlayer) {
            return; // player hündürlükcə əlçatmazdır, hücuma keçmə
        }

        if (absDistance < attackRange) {
            isWindingUp = true;
            windupTimer = windupDuration;
            return;
        }

        if (absDistance < detectionRange && absDistance > 5) {
            isMoving = true;
            float moveX = (distance > 0 ? speed : -speed) * delta;
            float newX = x + moveX;

            Rectangle testBounds = new Rectangle(newX, y, WIDTH, HEIGHT);
            boolean blocked = false;
            for (Rectangle rect : collisionRects) {
                if (testBounds.overlaps(rect)) {
                    blocked = true;
                    break;
                }
            }

            if (!blocked) {
                x = newX;
            }
        }
    }

    private TextureRegion getCurrentFrame() {
        TextureRegion frame;
        if (isStaggered) {
            frame = defendAnim.getKeyFrame(stateTime, true);
        } else if (isHurt) {
            frame = hurtAnim.getKeyFrame(hurtStateTime, false);
        } else if (isAttacking) {
            frame = attackAnim.getKeyFrame(attackTimer > 0 ? (attackDuration - attackTimer) : 0, false);
        } else if (isWindingUp) {
            frame = attentionAnim.getKeyFrame(windupTimer > 0 ? (windupDuration - windupTimer) : 0, false);
        } else if (isMoving) {
            frame = runAnim.getKeyFrame(stateTime, true);
        } else {
            frame = idleAnim.getKeyFrame(stateTime, true);
        }
        return frame;
    }

    public void renderSprite(SpriteBatch batch) {
        dieStateTime += Gdx.graphics.getDeltaTime();

        TextureRegion frame;
        if (isDead) {
            int frameIndex = (int) (dieStateTime / dieFrameDuration);
            if (frameIndex >= dieFrames.size) {
                frameIndex = dieFrames.size - 1;
            }
            frame = dieFrames.get(frameIndex);
        } else {
            frame = getCurrentFrame();
        }

        boolean shouldFlip = facingDirection < 0;
        if (frame.isFlipX() != shouldFlip) {
            frame.flip(true, false);
        }

        float drawWidth = 96;
        float drawHeight = 96;
        float offsetX = (drawWidth - WIDTH) / 2f;
        float offsetY = 40;

        batch.draw(frame, x - offsetX, y - offsetY, drawWidth, drawHeight);
    }

    public void renderHealthBar(ShapeRenderer shapeRenderer) {
        if (isDead) return;

        float barWidth = 16;
        float barHeight = 2;
        float barX = x + 8;
        float barY = y + HEIGHT - 5;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(0.2f, 0.2f, 0.2f, 1);
        shapeRenderer.rect(barX, barY, barWidth, barHeight);

        float healthPercent = (float) health / maxHealth;
        shapeRenderer.setColor(0, 0.8f, 0.1f, 1);
        shapeRenderer.rect(barX, barY, barWidth * healthPercent, barHeight);

        shapeRenderer.end();
    }

    public void takeDamage(int amount) {
        if (isDead) return;
        if (isVulnerable) {
            amount *= 2;
            isVulnerable = false;
        }

        health -= amount;
        isHurt = true;
        hurtStateTime = 0;

        if (health <= 0) {
            isDead = true;
            dieStateTime = 0;
        }
    }

    public void applyStagger() {
        isStaggered = true;
        staggerTimer = staggerDuration;
        isWindingUp = false;
        isAttacking = false;
    }

    public void applyPerfectParryStagger() {
        applyStagger();
        isVulnerable = true;
    }

    public void pushAwayFrom(float pusherCenterX, float amount, Array<Rectangle> collisionRects) {
        if (isDead) return;
        float centerX = x + WIDTH / 2f;
        float direction = centerX < pusherCenterX ? -1 : 1;
        float newX = x + direction * amount;

        Rectangle testBounds = new Rectangle(newX, y, WIDTH, HEIGHT);
        for (Rectangle rect : collisionRects) {
            if (testBounds.overlaps(rect)) {
                return; // divara doğru itələnə bilməz
            }
        }
        x = newX;
    }

    public void assassinate() {
        if (isDead) return;
        isDead = true;
        dieStateTime = 0;
    }

    public boolean isUnaware() {
        return !isAlerted;
    }

    private boolean hasLineOfSight(float playerCenterX, float playerCenterY, Array<Rectangle> collisionRects) {
        float startX = x + WIDTH / 2f;
        float startY = y + HEIGHT / 2f;
        float dx = playerCenterX - startX;
        float dy = playerCenterY - startY;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);

        if (distance < 1f) return true;

        int steps = (int) (distance / 4f) + 1;
        for (int i = 1; i < steps; i++) {
            float t = i / (float) steps;
            float checkX = startX + dx * t;
            float checkY = startY + dy * t;
            for (Rectangle rect : collisionRects) {
                if (rect.contains(checkX, checkY)) {
                    return false; // divar arada, görmür
                }
            }
        }
        return true;
    }

    public float getFacingDirection() {
        return facingDirection;
    }

    public void dispose() {
        for (Texture t : loadedTextures) {
            t.dispose();
        }
    }

    public boolean isDead() {
        return isDead;
    }

    public boolean isAttacking() {
        return isAttacking;
    }

    public boolean isWindingUp() {
        return isWindingUp;
    }

    public int getAttackDamage() {
        return attackDamage;
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, WIDTH, HEIGHT);
    }

    public Rectangle getAttackBounds() {
        float attackWidth = 30;
        float attackX = x + (facingDirection > 0 ? WIDTH : -attackWidth);
        return new Rectangle(attackX, y, attackWidth, HEIGHT);
    }
}
