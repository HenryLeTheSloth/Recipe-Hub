package com.recipehub.bowl;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BowlRepository extends JpaRepository<Bowl, Long> {

    Optional<Bowl> findByIdAndUser_Id(Long id, Long userId);

    List<Bowl> findByUser_IdOrderByUpdatedAtDescIdDesc(Long userId);
}
