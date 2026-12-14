package com.itca.timetable.repository;

import com.itca.timetable.entity.Classroom;
import com.itca.timetable.enums.RoomType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {
    boolean existsByRoomCode(String roomCode);
    List<Classroom> findByRoomType(RoomType roomType);
    boolean existsByRoomCodeAndIdNot(String roomCode, Long id);
}
