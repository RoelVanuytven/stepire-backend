package be.stepire.mapservice.model;

/** Waar een straatverhaal vandaan komt. */
public enum StorySource {
  /** Uit OpenStreetMap ({@code name:etymology:wikidata} of {@code name:etymology}). */
  OPENSTREETMAP,
  /** Uit een voorstel van een speler, goedgekeurd door een beheerder. */
  VOORSTEL
}
