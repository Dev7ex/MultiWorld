package com.dev7ex.multiworld.confirmation;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRegistry;
import com.dev7ex.multiworld.module.DefaultWorldModule;
import org.jetbrains.annotations.NotNull;

public class DefaultWorldConfirmationRegistry extends DefaultWorldModule implements WorldConfirmationRegistry {

    public DefaultWorldConfirmationRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @Override
    public void onEnable() {

    }

    @Override
    public void onDisable() {

    }

}
