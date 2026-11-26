package ym.xaryhub.runtime;

import org.bukkit.entity.Player;

public interface HubSource {
    /** Player owner thread. Call beforeShow before drawing when this source can handle the scene. */
    boolean refresh(Player player,Runnable beforeShow);
    /** Clears only this instance's Xerr slots. */
    void hide(Player player);
}
