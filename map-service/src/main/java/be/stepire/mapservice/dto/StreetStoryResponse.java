package be.stepire.mapservice.dto;

import be.stepire.mapservice.model.StorySource;
import java.util.List;

/**
 * Het verhaal van een straat zoals de app het krijgt.
 *
 * @param streetId de straat
 * @param streetName naam van de straat
 * @param status UNLOCKED, LOCKED of NONE
 * @param title naar wie of wat de straat genoemd is, of null
 * @param description korte omschrijving, of null
 * @param text inleiding van Wikipedia of uitleg uit een voorstel, of null
 * @param wikipediaUrl link naar Wikipedia, of null
 * @param source herkomst, of null
 * @param dates de dagen waarop de straat jarig is (enkel bij UNLOCKED)
 * @param birthday vandaag jarig, of null
 * @param suggestUrl MapComplete (thema etymologie) op deze straat
 */
public record StreetStoryResponse(
    String streetId,
    String streetName,
    String status,
    String title,
    String description,
    String text,
    String wikipediaUrl,
    StorySource source,
    List<StoryDateResponse> dates,
    StreetBirthday birthday,
    String suggestUrl) {}
