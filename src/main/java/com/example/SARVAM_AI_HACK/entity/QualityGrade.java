package com.example.SARVAM_AI_HACK.entity;

public enum QualityGrade {
    A(3),
    B(2),
    C(1);

    private final int rank;

    QualityGrade(int rank) {
        this.rank = rank;
    }

    public int getRank() {
        return rank;
    }

    public boolean meetsMinimum(QualityGrade minimum) {
        return this.rank >= minimum.rank;
    }
}
