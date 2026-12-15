package be.stepire.mapservice.dto;

import be.stepire.mapservice.model.StoryDateKind;

/**
 * De straat is vandaag jarig.
 *
 * @param title naar wie of wat de straat genoemd is
 * @param kind geboorte, sterfdag, feestdag of gebeurtenis
 * @param years hoeveel jaar geleden, of null bij een feestdag
 * @param multiplier 3, of 5 bij een rond jubileum (100, 150, 200 … jaar)
 */
public record StreetBirthday(String title, StoryDateKind kind, Integer years, int multiplier) {}
