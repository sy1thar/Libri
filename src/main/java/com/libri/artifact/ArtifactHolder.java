package com.libri.artifact;

public interface ArtifactHolder {
    ArtifactContainer libri$getArtifacts();
    boolean libri$isFlightGrantedByRing();
    void libri$setFlightGrantedByRing(boolean granted);
    /** Game time at which the Phoenix Pendant can save its owner again. */
    long libri$getPhoenixReadyAt();
    void libri$setPhoenixReadyAt(long gameTime);
}
