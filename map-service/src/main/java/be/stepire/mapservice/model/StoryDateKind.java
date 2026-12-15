package be.stepire.mapservice.model;

/** Soort datum in een straatverhaal: waarop is de straat jarig. */
public enum StoryDateKind {
  /** Geboortedag van de persoon (Wikidata P569). */
  GEBOORTE,
  /** Sterfdag van de persoon (Wikidata P570). */
  STERFDAG,
  /** Feestdag van een heilige (Wikidata P841). */
  FEESTDAG,
  /** Datum van een gebeurtenis, bv. een slag (Wikidata P585 of P580). */
  GEBEURTENIS
}
