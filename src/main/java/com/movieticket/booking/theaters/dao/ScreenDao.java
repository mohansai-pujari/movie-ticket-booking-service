package com.movieticket.booking.theaters.dao;

import com.movieticket.booking.theaters.entity.Screen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ScreenDao extends JpaRepository<Screen, Long> {

    List<Screen> findByTheater_IdOrderByScreenNumberAsc(Long theaterId);

    Optional<Screen> findByIdAndTheater_Id(Long id, Long theaterId);

    @Query("""
            SELECT sc FROM Screen sc
            JOIN FETCH sc.theater t
            WHERE LOWER(t.city) = LOWER(:city)
              AND (:theaterId IS NULL OR t.id = :theaterId)
            ORDER BY t.name ASC, sc.screenNumber ASC
            """)
    List<Screen> searchInCity(@Param("city") String city, @Param("theaterId") Long theaterId);
}
