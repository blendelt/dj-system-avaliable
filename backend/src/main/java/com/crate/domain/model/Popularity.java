package com.crate.domain.model;

/** Quão conhecida é uma faixa. Os critérios de cada nível ficam no prompt do Claude. */
public enum Popularity {
    /** Nos charts, labels grandes, muito tocada em sets. */
    KNOWN,
    /** Labels médias, algum destaque, fora dos charts principais. */
    MIDDLE,
    /** Labels pequenas, Bandcamp, tiragem limitada, poucas reproduções. */
    RARE
}
