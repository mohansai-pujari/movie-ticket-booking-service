package com.movieticket.booking.theaters.dao;

import com.movieticket.booking.theaters.entity.Theater;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface TheaterDao extends JpaRepository<Theater, Long> {

    @Query("""
            SELECT DISTINCT t FROM Theater t
            LEFT JOIN Show s ON s.theater.id = t.id
            WHERE LOWER(t.city) = LOWER(:city)
              AND (:movieId IS NULL OR s.movie.id = :movieId)
              AND (:dateStart IS NULL OR s.startTime >= :dateStart)
              AND (:dateEnd IS NULL OR s.startTime <= :dateEnd)
              AND (:name IS NULL OR LOWER(t.name) LIKE LOWER(CONCAT('%', :name, '%')))
            ORDER BY t.name ASC
            """)
    List<Theater> searchInCity(
            @Param("city") String city,
            @Param("movieId") Long movieId,
            @Param("dateStart") LocalDateTime dateStart,
            @Param("dateEnd") LocalDateTime dateEnd,
            @Param("name") String name);
}
