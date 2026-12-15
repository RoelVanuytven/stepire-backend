package be.stepire.mapservice.dto;

import java.util.List;

/**
 * Een voorgestelde lus voor de app.
 *
 * @param loopId volgnummer (1 = beste)
 * @param lengthMeters lengte van de lus
 * @param expectedPoints verwachte punten (zonder weer- of groepsbonus)
 * @param newStreets straten waar je nog nooit kwam (x2)
 * @param conquerableStreets straten die nog niet van jou zijn
 * @param streetNames de straten van de lus, in volgorde (hoogstens 8)
 * @param line de lus als {@code [lon, lat]}-punten, begin = einde
 * @param instructions START, de afslagen en FINISH, voor de gesproken route (sinds 0.16.0)
 */
public record LoopResponse(
    int loopId,
    int lengthMeters,
    int expectedPoints,
    int newStreets,
    int conquerableStreets,
    List<String> streetNames,
    List<List<Double>> line,
    List<LoopInstruction> instructions) {}
