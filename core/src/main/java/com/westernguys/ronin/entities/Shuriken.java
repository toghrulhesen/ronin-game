package com.westernguys.ronin.entities;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.westernguys.ronin.util.AssetIndex;

import java.util.Arrays;

public class Shuriken {
    private float x, y;
    private float speed = 500;
    private float direction; // 1 = sağa, -1 = sola
    private boolean isActive = true;
    private static final float SIZE = 10;

    private static Array<TextureRegion> sharedFrames;
    private static Array<Texture> sharedTextures;
    private float stateTime = 0;

    public Shuriken(float startX, float startY, float direction) {
        this.x = startX;
        this.y = startY;
        this.direction = direction;

        if (sharedFrames == null) {
            loadSharedFrames();
        }
    }

    private static void loadSharedFrames() {
        sharedFrames = new Array<>();
        sharedTextures = new Array<>();
        Array<String> paths = AssetIndex.pngFilesInFolder("player/shuriken");
        for (String path : paths) {
            Texture tex = new Texture(Gdx.files.internal(path));
            sharedTextures.add(tex);
            sharedFrames.add(new TextureRegion(tex));
        }
    }

    public static TextureRegion getIconFrame() {
        if (sharedFrames == null) {
            loadSharedFrames();
        }
        return sharedFrames.first();
    }

    public void update(float delta, Array<Rectangle> collisionRects) {
        if (!isActive) return;

        stateTime += delta;
        x += speed * direction * delta;

        Rectangle bounds = getBounds();
        for (Rectangle rect : collisionRects) {
            if (bounds.overlaps(rect)) {
                isActive = false;
                return;
            }
        }
    }

    public void render(SpriteBatch batch) {
        if (!isActive) return;
        Animation<TextureRegion> spinAnim = new Animation<>(0.08f, sharedFrames, Animation.PlayMode.LOOP);
        TextureRegion frame = spinAnim.getKeyFrame(stateTime);
        batch.draw(frame, x - SIZE / 2, y - SIZE / 2, SIZE, SIZE);
    }

    public boolean isActive() {
        return isActive;
    }

    public void deactivate() {
        isActive = false;
    }

    public Rectangle getBounds() {
        return new Rectangle(x - SIZE / 2, y - SIZE / 2, SIZE, SIZE);
    }

    public static void disposeShared() {
        if (sharedTextures != null) {
            for (Texture t : sharedTextures) {
                t.dispose();
            }
            sharedTextures = null;
            sharedFrames = null;
        }
    }
}
