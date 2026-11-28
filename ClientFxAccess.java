package dev.spaceblade.client.fx;

import dev.spaceblade.client.ClientFx;

/** Тонкая обёртка, чтобы эффекты могли порождать другие эффекты. */
public final class ClientFxAccess {
    private ClientFxAccess() { }
    public static void add(Fx fx) { ClientFx.add(fx); }
}
