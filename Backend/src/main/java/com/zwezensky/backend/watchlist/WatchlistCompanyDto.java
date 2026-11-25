package com.zwezensky.backend.watchlist;

public record WatchlistCompanyDto(long id, BoardType boardType, String boardSlug, String companyName) {

    static WatchlistCompanyDto from(WatchlistCompany company) {
        return new WatchlistCompanyDto(
                company.getId(), company.getBoardType(), company.getBoardSlug(), company.getCompanyName());
    }
}
