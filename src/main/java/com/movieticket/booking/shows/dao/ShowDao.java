package com.movieticket.booking.shows.dao;

import com.movieticket.booking.shows.entity.Show;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ShowDao extends JpaRepository<Show, Long> {

    List<Show> findByMovie_Id(Long movieId);

    @Query("""
            SELECT s FROM Show s
            JOIN FETCH s.movie m
            WHERE s.screen.id = :screenId
              AND s.startTime >= :searchFrom
              AND s.startTime < :windowEnd
              AND (:excludeShowId IS NULL OR s.id <> :excludeShowId)
            ORDER BY s.startTime ASC
            """)
    List<Show> findScheduleCandidates(
            @Param("screenId") Long screenId,
            @Param("searchFrom") LocalDateTime searchFrom,
            @Param("windowEnd") LocalDateTime windowEnd,
            @Param("excludeShowId") Long excludeShowId);

    @Query("""
            SELECT s FROM Show s
            JOIN FETCH s.movie m
            JOIN FETCH s.theater t
            JOIN FETCH s.screen sc
            WHERE LOWER(t.city) = LOWER(:city)
              AND (:movieId IS NULL OR m.id = :movieId)
              AND (:theaterId IS NULL OR t.id = :theaterId)
              AND (:screenId IS NULL OR sc.id = :screenId)
              AND (:dateStart IS NULL OR s.startTime >= :dateStart)
              AND (:dateEnd IS NULL OR s.startTime <= :dateEnd)
              AND (:upcoming = false OR s.startTime > :now)
              AND (:genre IS NULL OR LOWER(m.genre) = LOWER(:genre))
              AND (:title IS NULL OR LOWER(m.title) LIKE LOWER(CONCAT('%', :title, '%')))
            ORDER BY s.startTime ASC
            """)
    List<Show> search(
            @Param("city") String city,
            @Param("movieId") Long movieId,
            @Param("theaterId") Long theaterId,
            @Param("screenId") Long screenId,
            @Param("dateStart") LocalDateTime dateStart,
            @Param("dateEnd") LocalDateTime dateEnd,
            @Param("upcoming") boolean upcoming,
            @Param("now") LocalDateTime now,
            @Param("genre") String genre,
            @Param("title") String title);
}
