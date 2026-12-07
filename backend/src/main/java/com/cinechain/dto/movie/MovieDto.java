package com.cinechain.dto.movie;

import com.cinechain.entity.Cinema;
import com.cinechain.entity.Movie;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MovieDto {
    private Long id;
    private String title;
    private String description;
    private String genre;
    private String language;
    private Integer durationMinutes;
    private String posterUrl;
    private String trailerUrl;
    private LocalDate releaseDate;
    private Double rating;
    private String status;
    private List<Long> cinemaIds;
    private List<CinemaSummary> cinemas;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CinemaSummary {
        private Long id;
        private String name;
        private String city;
    }

    public static MovieDto from(Movie movie) {
        List<CinemaSummary> cinemaList = movie.getCinemas() == null
                ? Collections.emptyList()
                : movie.getCinemas().stream()
                    .map(c -> CinemaSummary.builder()
                            .id(c.getId())
                            .name(c.getName())
                            .city(c.getCity())
                            .build())
                    .toList();

        return MovieDto.builder()
                .id(movie.getId())
                .title(movie.getTitle())
                .description(movie.getDescription())
                .genre(movie.getGenre())
                .language(movie.getLanguage())
                .durationMinutes(movie.getDurationMinutes())
                .posterUrl(movie.getPosterUrl())
                .trailerUrl(movie.getTrailerUrl())
                .releaseDate(movie.getReleaseDate())
                .rating(movie.getRating())
                .status(movie.getStatus())
                .cinemaIds(cinemaList.stream().map(CinemaSummary::getId).toList())
                .cinemas(cinemaList)
                .createdAt(movie.getCreatedAt())
                .updatedAt(movie.getUpdatedAt())
                .build();
    }
}
