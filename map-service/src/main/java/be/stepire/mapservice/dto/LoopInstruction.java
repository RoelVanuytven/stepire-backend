package be.stepire.mapservice.dto;

import java.util.List;

/**
 * Eén instructie van een lus, zodat de app de route kan voorlezen.
 *
 * @param atMeters na hoeveel meter van de lus (0 = start)
 * @param turn wat je daar doet
 * @param streetName de straat waar je daarna in loopt (leeg bij {@link TurnType#FINISH})
 * @param point waar, als {@code [lon, lat]}
 */
public record LoopInstruction(int atMeters, TurnType turn, String streetName, List<Double> point) {}
