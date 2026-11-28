/*
 * This file is part of Stolym Studios project, licensed under the GPL-3.0 License.
 * Full license text is available in the LICENSE file in the project root.
 */

package dev.stolym.vyne.core;

public final class VyneBranding {
    private VyneBranding() {}

    public static String line() {
        int fabricMods = dev.stolym.vyne.game.FabricMods.loaded().size();
        return "Vyne " + VyneLauncher.VERSION + " (" + fabricMods + (fabricMods == 1 ? " Fabric mod" : " Fabric mods") + ")";
    }
}
