package be.stepire.mapservice.dto;

import java.util.List;

/**
 * Wat Wikidata zegt over de naamgever van een straat.
 *
 * @param wikidataId Wikidata-id
 * @param title naam (Nederlands, anders Engels)
 * @param description korte omschrijving, of null
 * @param wikipediaLang taal van het Wikipedia-artikel (nl of en), of null
 * @param wikipediaTitle titel van het Wikipedia-artikel, of null
 * @param dates dagen (geboorte, sterfdag, gebeurtenis); feestdagen zijn hier nog item-id's
 * @param feastDayItems Wikidata-id's van feestdagen (bv. "19 maart"), nog op te zoeken
 */
public record NamesakeInfo(
    String wikidataId,
    String title,
    String description,
    String wikipediaLang,
    String wikipediaTitle,
    List<Anniversary> dates,
    List<String> feastDayItems) {}
