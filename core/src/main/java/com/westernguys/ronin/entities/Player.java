package com.westernguys.ronin.entities;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.westernguys.ronin.util.AssetIndex;

import java.util.Arrays;

public class Player {
    private float x, y;
    private static final float WIDTH = 32;
    private static final float HEIGHT = 32;

    private float speed = 200;
    private float velocityY = 0;
    private float gravity = -1200;
    private boolean isOnGround = false;
    private boolean isMoving = false;
    private float lastGroundY;

    private boolean isDashing = false;
    private float dashTimer = 0;
    private float dashDuration = 0.2f;
    private float dashSpeed = 400;
    private float facingDirection = 1;

    private boolean isAttacking = false;
    private float attackTimer = 0;
    private float attackDuration = 0.15f;
    private boolean attackJustStarted = false;

    private boolean assassinateJustPressed = false;
    private boolean assassinateAvailable = false;

    private boolean isParrying = false;
    private float parryTimer = 0;
    private float parryDuration = 0.2f;

    private int maxHealth = 100;
    private int health = maxHealth;
    private boolean isDead = false;
    private boolean isInvulnerable = false;
    private float invulnerableTimer = 0;
    private float invulnerableDuration = 0.5f;
    private float hurtStateTime = 0;

    // --- Animasiya ---
    private Animation<TextureRegion> idleAnim;
    private Animation<TextureRegion> runAnim;
    private Animation<TextureRegion> jumpAnim;
    private Animation<TextureRegion> landAnim;
    private Array<TextureRegion> fallFrames;
    private float fallFrameDuration = 0.015f;
    private Animation<TextureRegion> attackAnim;
    private Animation<TextureRegion> parryAnim;
    private Animation<TextureRegion> hurtAnim;
    private Animation<TextureRegion> dieAnim;
    private float stateTime = 0;
    private Array<Texture> loadedTextures = new Array<>();
    private Animation<TextureRegion> climbAnim;

    // tutunma dirmanma
    private boolean isTouchingWallLeft = false;
    private boolean isTouchingWallRight = false;
    private boolean isWallGrabbing = false;
    private boolean isClimbing = false;
    private boolean grabbedRight = false;
    private int jumpsUsed = 0;
    private int maxJumps = 2;

    private boolean isLanding = false;
    private float landStateTime = 0;
    private float fallStateTime = 0;
    private boolean wasFalling = false;
    private float mantleGraceTimer = 0; // mantle bitəndən sonra qısa müddət fall/jump göstərilmir
    private float groundContactTimer = 0;
    private float lastGroundContactDuration = 999f;
    private float airborneTimer = 0;

    private boolean isMantling = false;
    private float mantleTimer = 0;
    private float mantleDuration = 0.25f;
    private float mantleStartX, mantleStartY, mantleEndX, mantleEndY;

    //shuriken
    private Animation<TextureRegion> throwAnim;
    private boolean isThrowing = false;
    private float throwTimer = 0;
    private float throwDuration = 0.3f;
    private boolean throwJustStarted = false;
    private float throwCooldown = 0.5f;
    private float throwCooldownTimer = 0;
    private int maxShurikenAmmo = 5;
    private int shurikenAmmo = maxShurikenAmmo;


    public Player(float startX, float startY) {
        this.x = startX;
        this.y = startY;
        this.lastGroundY = startY;

        idleAnim = loadAnimation("player/idle", 0.15f);
        runAnim = loadAnimation("player/run", 0.08f);
        jumpAnim = loadAnimation("player/jump", 0.1f);
        fallFrames = loadFrames("player/fall");
        landAnim = loadAnimation("player/land", 0.010f);
        attackAnim = loadAnimation("player/attack", 0.05f);
        parryAnim = loadAnimation("player/parry/with effects", 0.05f);
        hurtAnim = loadAnimation("player/hurt", 0.1f);
        dieAnim = loadAnimation("player/die", 0.2f);
        climbAnim = loadAnimation("player/climb", 0.15f);
        throwAnim = loadAnimation("player/throw", 0.05f);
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

    private TextureRegion getFallFrame(float time) {
        int frameIndex = (int) (time / fallFrameDuration);
        if (frameIndex >= fallFrames.size) {
            frameIndex = fallFrames.size - 1; // son kadrda dondur
        }
        if (frameIndex < 0) {
            frameIndex = 0;
        }
        return fallFrames.get(frameIndex);
    }

    private Rectangle findLedgeRect(Array<Rectangle> collisionRects, boolean searchRight) {
        float searchX = searchRight ? x + WIDTH + 5 : x - 5;
        Rectangle topMost = null;
        for (Rectangle rect : collisionRects) {
            if (rect.x <= searchX && searchX <= rect.x + rect.width) {
                if (rect.y > y - 20 && rect.y <= y + HEIGHT - 10) {
                    if (topMost == null || rect.y > topMost.y) {
                        topMost = rect;
                    }
                }
            }
        }

        if (topMost == null) return null;

        // Yoxla: bu blokun ÜSTÜNDƏ başqa collision var mı?
        for (Rectangle rect : collisionRects) {
            if (Math.abs(rect.x - topMost.x) < 1f && Math.abs(rect.y - (topMost.y + 32)) < 1f) {
                return null; // üstündə divar var, bu, "kənar" deyil
            }
        }

        return topMost;
    }

    public void update(float delta, Array<Rectangle> collisionRects) {
        stateTime += delta;

        if (isInvulnerable) {
            invulnerableTimer -= delta;
            hurtStateTime += delta;
            if (invulnerableTimer <= 0) {
                isInvulnerable = false;
            }
        }

        if (isLanding) {
            landStateTime += delta;
            if (landStateTime > landAnim.getAnimationDuration()) {
                isLanding = false;
            }
        }

        if (mantleGraceTimer > 0) {
            mantleGraceTimer -= delta;
        }

        // Dash başlatma
        if (Gdx.input.isKeyJustPressed(Input.Keys.SHIFT_LEFT) && !isDashing) {
            isDashing = true;
            dashTimer = dashDuration;
        }
        if (isDashing) {
            dashTimer -= delta;
            if (dashTimer <= 0) {
                isDashing = false;
            }
        }

        // Üfüqi hərəkət (X oxu) — grab zamanı bloklanır
        float moveX = 0;
        isMoving = false;
        if (!isWallGrabbing) {
            if (isDashing) {
                moveX = dashSpeed * facingDirection * delta;
                isMoving = true;
            } else {
                if (Gdx.input.isKeyPressed(Input.Keys.D)) {
                    moveX = speed * delta;
                    facingDirection = 1;
                    isMoving = true;
                }
                if (Gdx.input.isKeyPressed(Input.Keys.A)) {
                    moveX = -speed * delta;
                    facingDirection = -1;
                    isMoving = true;
                }
            }
        }

        x += moveX;
        Rectangle bounds = getBounds();
        for (Rectangle rect : collisionRects) {
            if (bounds.overlaps(rect)) {
                if (moveX > 0) {
                    x = rect.x - bounds.width;
                } else if (moveX < 0) {
                    x = rect.x + rect.width;
                }
                bounds = getBounds();
            }
        }

        // Ledge (kənar) aşkarlama: əl hündürlüyündə divar var, üstündə YOXDUR
        float reach = 10;
        float tileHeight = 32;
        float handHeightMin = 0;
        float handHeightMax = HEIGHT - 25;

        Rectangle handRectRight = new Rectangle(x + WIDTH, y + handHeightMin, reach, handHeightMax - handHeightMin);
        Rectangle handRectLeft = new Rectangle(x - reach, y + handHeightMin, reach, handHeightMax - handHeightMin);

        boolean wallAtHandRight = false;
        boolean wallAtHandLeft = false;
        for (Rectangle rect : collisionRects) {
            if (handRectRight.overlaps(rect)) wallAtHandRight = true;
            if (handRectLeft.overlaps(rect)) wallAtHandLeft = true;
        }
        isTouchingWallRight = wallAtHandRight;
        isTouchingWallLeft = wallAtHandLeft;

        // --- E: Grab başlat, ya da (grab-dayarkən) Mantle et ---
        boolean eJustPressed = Gdx.input.isKeyJustPressed(Input.Keys.E);
        boolean spaceJustPressed = Gdx.input.isKeyJustPressed(Input.Keys.SPACE);

        if (isWallGrabbing) {
            if ((eJustPressed || spaceJustPressed) && !isMantling) {
                // Mantle-ə başla (animasiyalı keçid)
                isMantling = true;
                mantleTimer = mantleDuration;
                mantleStartX = x;
                mantleStartY = y;
                mantleEndX = x + (grabbedRight ? 12 : -12);
                mantleEndY = y + tileHeight;
                isWallGrabbing = false;
                isClimbing = false;
            }
        }

        if (isMantling) {
            mantleTimer -= delta;
            float progress = 1f - (mantleTimer / mantleDuration);
            progress = Math.min(progress, 1f);
            x = mantleStartX + (mantleEndX - mantleStartX) * progress;
            y = mantleStartY + (mantleEndY - mantleStartY) * progress;
            if (mantleTimer <= 0) {
                isMantling = false;
                velocityY = 0;
                jumpsUsed = 0;
                mantleGraceTimer = 0.2f;
                wasFalling = false;
            }
        } else if (eJustPressed && !isOnGround) {
            if (isTouchingWallRight) {
                Rectangle wall = findLedgeRect(collisionRects, true);
                if (wall != null) {
                    isWallGrabbing = true;
                    grabbedRight = true;
                    facingDirection = 1;
                    velocityY = 0;
                    y = wall.y - HEIGHT + 38;
                    x = wall.x - WIDTH + 10; // divara sıx yapış
                }
            } else if (isTouchingWallLeft) {
                Rectangle wall = findLedgeRect(collisionRects, false);
                if (wall != null) {
                    isWallGrabbing = true;
                    grabbedRight = false;
                    facingDirection = -1;
                    velocityY = 0;
                    y = wall.y - HEIGHT + 38;
                    x = wall.x + wall.width - 10; // divara sıx yapış
                }
            }
        }

        // --- Qravitasiya (grab/mantle zamanı dayanır) ---
        if (isWallGrabbing || isMantling) {
            velocityY = 0;
        } else {
            velocityY += gravity * delta;
        }
        float moveY = (isWallGrabbing || isMantling) ? 0 : velocityY * delta;
        y += moveY;

        bounds = getBounds();
        boolean wasOnGround = isOnGround;
        isOnGround = false;
        for (Rectangle rect : collisionRects) {
            if (bounds.overlaps(rect)) {
                if (moveY < 0) {
                    y = rect.y + rect.height;
                    velocityY = 0;
                    isOnGround = true;
                } else if (moveY > 0) {
                    y = rect.y - bounds.height;
                    velocityY = 0;
                }
                bounds = getBounds();
            }
        }
        // Yerlə təmasın nə qədər davam etdiyini izləyirik (pilləkən kənarlarındakı
        // anlıq toxunuşları "əsl dayanma" saymamaq üçün)
        if (isOnGround) {
            groundContactTimer += delta;
        } else {
            if (wasOnGround) {
                lastGroundContactDuration = groundContactTimer;
            }
            groundContactTimer = 0;
        }

        // Havada nə qədər qaldığımızı izləyirik (pilləkən arası mikro-sıçrayışları
        // "əsl eniş" saymamaq üçün)
        if (!isOnGround) {
            airborneTimer += delta;
        }

        if (isOnGround) {
            jumpsUsed = 0;
            lastGroundY = y; // son dəfə ayağının yerə dəydiyi əsl zəmin səviyyəsi
            boolean realAirTime = airborneTimer > 0.1f;
            // mantle-dən yeni çıxmışıqsa VƏ əsl havada qalmışıqsa, "landing" sayılır
            if (!wasOnGround && mantleGraceTimer <= 0 && realAirTime) {
                isLanding = true; // hava vəziyyətindən yerə dəyən an
                landStateTime = 0;
            }
            airborneTimer = 0;
            wasFalling = false;
        } else if (velocityY < 0) {
            if (!wasFalling) {
                boolean briefStepTouch = lastGroundContactDuration < 0.12f;
                if (!briefStepTouch) {
                    fallStateTime = 0; // əsl YENİ düşmə — animasiyanı sıfırla
                }
                // qısa pillə toxunuşu idisə, fallStateTime-ı sıfırlamırıq — animasiya davam edir
                wasFalling = true;
            }
            fallStateTime += delta;
        } else {
            wasFalling = false; // hələ qalxır (jump), fall başlamayıb
        }

        // --- Tullanma / Cüt tullanma (yalnız grab-da DEYİLSƏ) ---
        if (!isWallGrabbing && spaceJustPressed && jumpsUsed < maxJumps) {
            velocityY = 400;
            jumpsUsed++;
        }

        // Zərbə (assassinate mümkündürsə, sol klik assassinate edir)
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT) && !isAttacking && !isParrying) {
            if (assassinateAvailable) {
                assassinateJustPressed = true;
            } else {
                isAttacking = true;
                attackTimer = attackDuration;
                attackJustStarted = true;
            }
        }
        if (isAttacking) {
            attackTimer -= delta;
            if (attackTimer <= 0) {
                isAttacking = false;
            }
        }


        // Shuriken atma (cooldown + ammo limiti ilə)
        if (throwCooldownTimer > 0) {
            throwCooldownTimer -= delta;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.CONTROL_LEFT) && !isAttacking && !isParrying && !isThrowing
            && throwCooldownTimer <= 0 && shurikenAmmo > 0) {
            isThrowing = true;
            throwTimer = throwDuration;
            throwJustStarted = true;
            throwCooldownTimer = throwCooldown;
            shurikenAmmo--;
        }
        if (isThrowing) {
            throwTimer -= delta;
            if (throwTimer <= 0) {
                isThrowing = false;
            }
        }

        // Parry
        if (Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT) && !isAttacking && !isParrying) {
            isParrying = true;
            parryTimer = parryDuration;
        }
        if (isParrying) {
            parryTimer -= delta;
            if (parryTimer <= 0) {
                isParrying = false;
            }
        }
    }

    private TextureRegion getCurrentFrame() {
        if (isThrowing) {
            return throwAnim.getKeyFrame(throwTimer > 0 ? (throwDuration - throwTimer) : 0, false);
        }
        if (isDead) {
            return dieAnim.getKeyFrame(stateTime, false);
        }
        if (isInvulnerable && hurtStateTime < hurtAnim.getAnimationDuration()) {
            return hurtAnim.getKeyFrame(hurtStateTime, false);
        }
        if (isParrying) {
            return parryAnim.getKeyFrame(parryTimer > 0 ? (parryDuration - parryTimer) : 0, false);
        }
        if (isAttacking) {
            return attackAnim.getKeyFrame(attackTimer > 0 ? (attackDuration - attackTimer) : 0, false);
        }
        if (isMantling) {
            return climbAnim.getKeyFrame(stateTime, true);
        }
        if (isWallGrabbing) {
            if (isClimbing) {
                return climbAnim.getKeyFrame(stateTime, true);
            } else {
                return climbAnim.getKeyFrame(0, false); // asılı qalma — sabit ilk kadr
            }
        }

        if (isLanding) {
            return landAnim.getKeyFrame(landStateTime, false);
        }
        if (!isOnGround) {
            boolean tooBriefToShow = airborneTimer < 0.08f; // pilləkən pillə-addım keçidi, əsl düşmə deyil
            if (mantleGraceTimer > 0 || tooBriefToShow) {
                // fall/jump göstərmə — sadəcə davam edən hərəkət/idle
                if (isMoving) {
                    return runAnim.getKeyFrame(stateTime, true);
                }
                return idleAnim.getKeyFrame(stateTime, true);
            } else if (velocityY > 0) {
                return jumpAnim.getKeyFrame(stateTime, true);
            } else {
                return getFallFrame(fallStateTime);
            }
        }
        if (isMoving) {
            return runAnim.getKeyFrame(stateTime, true);
        }
        return idleAnim.getKeyFrame(stateTime, true);
    }

    public void render(SpriteBatch batch) {
        TextureRegion frame = getCurrentFrame();

        boolean shouldFlip = facingDirection < 0;
        if (frame.isFlipX() != shouldFlip) {
            frame.flip(true, false);
        }

        float drawWidth = 64; // karakterin width i
        float drawHeight = 64;//karakterin  heighti
        float offsetX = (drawWidth - WIDTH) / 2f;
        float offsetY = 17; // bunu tənzimləyəcəyik

        batch.draw(frame, x - offsetX, y - offsetY, drawWidth, drawHeight);
    }

    public void takeDamage(int amount) {
        if (isInvulnerable || isDead) return;

        health -= amount;
        isInvulnerable = true;
        invulnerableTimer = invulnerableDuration;
        hurtStateTime = 0;

        if (health <= 0) {
            health = 0;
            isDead = true;
            stateTime = 0;
        }
    }

    public void killInstantly() {
        if (isDead) return;
        health = 0;
        isDead = true;
        stateTime = 0;
    }

    public void dispose() {
        for (Texture t : loadedTextures) {
            t.dispose();
        }
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getLastGroundY() {
        return lastGroundY;
    }

    public boolean isOnGround() {
        return isOnGround;
    }

    public float getVelocityY() {
        return velocityY;
    }

    public int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    public boolean isDead() {
        return isDead;
    }

    public boolean isAttacking() {
        return isAttacking;
    }

    public boolean isParrying() {
        return isParrying;
    }

    public boolean consumeAttackJustStarted() {
        if (attackJustStarted) {
            attackJustStarted = false;
            return true;
        }
        return false;
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, WIDTH, HEIGHT);
    }

    public Rectangle getAttackBounds() {
        float swordX = x + (facingDirection > 0 ? WIDTH : -20);
        return new Rectangle(swordX, y + 5, 20, 20);
    }

    public boolean consumeThrowJustStarted() {
        if (throwJustStarted) {
            throwJustStarted = false;
            return true;
        }
        return false;
    }

    public boolean isFacingRight() {
        return facingDirection > 0;
    }

    public int getShurikenAmmo() {
        return shurikenAmmo;
    }

    public int getMaxShurikenAmmo() {
        return maxShurikenAmmo;
    }

    public void addShurikenAmmo(int amount) {
        shurikenAmmo = Math.min(shurikenAmmo + amount, maxShurikenAmmo);
    }

    public boolean isWallGrabbing() {
        return isWallGrabbing;
    }



    public void setAssassinateAvailable(boolean available) {
        this.assassinateAvailable = available;
    }

    public boolean consumeAssassinateJustStarted() {
        if (assassinateJustPressed) {
            assassinateJustPressed = false;
            return true;
        }
        return false;
    }

    public void blockHorizontally(Rectangle enemyBounds) {
        float playerCenterX = x + WIDTH / 2f;
        float enemyCenterX = enemyBounds.x + enemyBounds.width / 2f;
        if (playerCenterX < enemyCenterX) {
            x = enemyBounds.x - WIDTH;
        } else {
            x = enemyBounds.x + enemyBounds.width;
        }
    }

    public void preventSinkingInto(float surfaceY) {
        // Player enemy-nin başının altına "batmasın" deyə, ayağını enemy-nin başı
        // səviyyəsində saxlayırıq (isOnGround-a toxunmuruq ki, plunge-assassinate şərti pozulmasın)
        if (y < surfaceY) {
            y = surfaceY;
        }
    }

    public Rectangle getLedgeAssassinateBounds() {
        // Wall-grab zamanı, başının üstündəki blokun sahəsi (düşmən orada dayanırsa tutulur)
        float zoneWidth = 32;
        float zoneHeight = 32;
        float zoneX = x + (WIDTH - zoneWidth) / 2f;
        float zoneY = y + HEIGHT;
        return new Rectangle(zoneX, zoneY, zoneWidth, zoneHeight);
    }

}
