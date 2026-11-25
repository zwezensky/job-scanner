package com.zwezensky.backend.watchlist;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WatchlistCompanyRepository extends JpaRepository<WatchlistCompany, Long> {

    List<WatchlistCompany> findByBoardTypeOrderByCompanyName(BoardType boardType);

    List<WatchlistCompany> findAllByOrderByCompanyName();

    boolean existsByBoardTypeAndBoardSlug(BoardType boardType, String boardSlug);
}
