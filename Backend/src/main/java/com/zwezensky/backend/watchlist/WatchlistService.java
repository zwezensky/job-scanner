package com.zwezensky.backend.watchlist;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class WatchlistService {

    private final WatchlistCompanyRepository watchlistCompanyRepository;

    public WatchlistService(WatchlistCompanyRepository watchlistCompanyRepository) {
        this.watchlistCompanyRepository = watchlistCompanyRepository;
    }

    public List<WatchlistCompanyDto> listCompanies() {
        return watchlistCompanyRepository.findAllByOrderByCompanyName().stream()
                .map(WatchlistCompanyDto::from)
                .toList();
    }

    public WatchlistCompanyDto addCompany(NewWatchlistCompanyDto newCompany) {
        if (watchlistCompanyRepository.existsByBoardTypeAndBoardSlug(newCompany.boardType(), newCompany.boardSlug())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    newCompany.boardType() + " board '" + newCompany.boardSlug() + "' is already on the watchlist");
        }
        WatchlistCompany company = new WatchlistCompany(newCompany.boardType(), newCompany.boardSlug(), newCompany.companyName());
        return WatchlistCompanyDto.from(watchlistCompanyRepository.save(company));
    }

    public void removeCompany(long id) {
        if (!watchlistCompanyRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No watchlist company with id " + id);
        }
        watchlistCompanyRepository.deleteById(id);
    }
}
