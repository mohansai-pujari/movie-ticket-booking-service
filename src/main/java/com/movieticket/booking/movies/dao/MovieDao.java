package com.movieticket.booking.movies.dao;

import com.movieticket.booking.movies.entity.Movie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MovieDao extends JpaRepository<Movie, Long> {

    @Query("""
            SELECT DISTINCT m FROM Movie m
            INNER JOIN Show s ON s.movie.id = m.id
            INNER JOIN s.theater t
            WHERE LOWER(t.city) = LOWER(:city)
              AND (:theaterId IS NULL OR t.id = :theaterId)
              AND (:dateStart IS NULL OR s.startTime >= :dateStart)
              AND (:dateEnd IS NULL OR s.startTime <= :dateEnd)
              AND (:upcoming = false OR s.startTime > :now)
              AND (:genre IS NULL OR LOWER(m.genre) = LOWER(:genre))
              AND (:title IS NULL OR LOWER(m.title) LIKE LOWER(CONCAT('%', :title, '%')))
            ORDER BY m.title ASC
            """)
    List<Movie> searchInCity(
            @Param("city") String city,
            @Param("theaterId") Long theaterId,
            @Param("dateStart") LocalDateTime dateStart,
            @Param("dateEnd") LocalDateTime dateEnd,
            @Param("upcoming") boolean upcoming,
            @Param("now") LocalDateTime now,
            @Param("genre") String genre,
            @Param("title") String title);
}
