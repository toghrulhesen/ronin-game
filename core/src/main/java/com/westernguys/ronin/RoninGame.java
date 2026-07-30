package com.westernguys.ronin;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Game;
import com.westernguys.ronin.screens.MainMenuScreen;
/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class RoninGame extends Game {

    @Override
    public void create() {
        setScreen(new MainMenuScreen(this));
    }
}

