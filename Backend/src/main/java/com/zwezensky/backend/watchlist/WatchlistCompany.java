package com.zwezensky.backend.watchlist;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A company whose job board is fetched on every run. Its name is what jobs and the digest show. */
@Entity
@Table(name = "watchlist_company")
public class WatchlistCompany {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "board_type", nullable = false, length = 20)
    private BoardType boardType;

    @Column(name = "board_slug", nullable = false, length = 100)
    private String boardSlug;

    @Column(name = "company_name", nullable = false, length = 200)
    private String companyName;

    protected WatchlistCompany() {
    }

    public WatchlistCompany(BoardType boardType, String boardSlug, String companyName) {
        this.boardType = boardType;
        this.boardSlug = boardSlug;
        this.companyName = companyName;
    }

    public Long getId() {
        return id;
    }

    public BoardType getBoardType() {
        return boardType;
    }

    public String getBoardSlug() {
        return boardSlug;
    }

    public String getCompanyName() {
        return companyName;
    }
}
