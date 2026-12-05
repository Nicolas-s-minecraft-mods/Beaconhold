package io.github.nicolasgoyon.safehaven.menu;

/** A beacon menu with the part of the mod. The mixin of the beacon menu implements this interface. */
public interface BeaconFunctionsHolder {
    /**
     * Gives the part of the mod of the beacon menu.
     *
     * @return the part of the mod
     */
    BeaconMenuFunctions safehaven$functions();
}
